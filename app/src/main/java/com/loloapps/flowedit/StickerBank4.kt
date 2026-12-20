package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerArt.star4
import com.loloapps.flowedit.StickerArt.burst
import com.loloapps.flowedit.StickerBank.fit
import com.loloapps.flowedit.StickerBank.glow
import com.loloapps.flowedit.StickerBank.hz
import com.loloapps.flowedit.StickerBank.roundRect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Fourth part of the sticker bank: achievement and award stickers, and round faces. */
object StickerBank4 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    private val WHITE = Color.WHITE
    private val GOLD1 = 0xFFFFE082.toInt()
    private val GOLD2 = 0xFFFFA000.toInt()
    private val GOLDE = 0xFF8D5A00.toInt()
    private val SIL1 = 0xFFF5F5F5.toInt()
    private val SIL2 = 0xFF9E9E9E.toInt()
    private val SILE = 0xFF616161.toInt()
    private val BRO1 = 0xFFFFCC80.toInt()
    private val BRO2 = 0xFFB5651D.toInt()
    private val BROE = 0xFF6D3A0C.toInt()
    private val YEL1 = 0xFFFFEE58.toInt()
    private val YEL2 = 0xFFFFB300.toInt()
    private val YELE = 0xFFB26A00.toInt()
    private val BROWN = 0xFF4E2A0B.toInt()

    init {
        achievement()
        faces()
    }

    internal fun disc(c: Canvas, cx: Float, cy: Float, r: Float, top: Int, bot: Int, edge: Int, w: Float = 7f) {
        gloss(c, Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }, top, bot, edge, w)
    }

    internal fun star5(cx: Float, cy: Float, ro: Float, ri: Float): Path = Path().apply {
        for (i in 0 until 10) {
            val a = -PI / 2 + i * PI / 5
            val r = if (i % 2 == 0) ro else ri
            val x = (cx + r * cos(a)).toFloat()
            val y = (cy + r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    internal fun poly(vararg p: Float): Path = Path().apply {
        moveTo(p[0], p[1])
        var i = 2
        while (i + 1 < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
        close()
    }

    /** Big letters with a dark outline, like a game banner. */
    internal fun bigText(c: Canvas, s: String, cx: Float, cy: Float, maxW: Float, size: Float, fill: Int, edge: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = size
        }
        val w = p.measureText(s)
        if (w > maxW) p.textSize = size * maxW / w
        val fm = p.fontMetrics
        val y = cy - (fm.ascent + fm.descent) / 2f
        p.style = Paint.Style.STROKE
        p.strokeWidth = p.textSize * 0.16f
        p.strokeJoin = Paint.Join.ROUND
        p.color = edge
        c.drawText(s, cx, y, p)
        p.style = Paint.Style.FILL
        p.color = fill
        c.drawText(s, cx, y, p)
    }

    private fun sparkles(c: Canvas, f: Int) {
        val xs = floatArrayOf(44f, 212f, 30f, 226f, 128f)
        val ys = floatArrayOf(48f, 56f, 150f, 150f, 16f)
        for (i in xs.indices) {
            val on = (i + f) % 3 != 0
            if (on) c.drawPath(star4(xs[i], ys[i], 12f + 6f * ((i + f) % 3), 0.28f), fillP().apply { color = 0xFFFFFFFF.toInt() })
        }
    }

    private fun trophy(c: Canvas, f: Int, spark: Boolean) {
        c.drawArc(RectF(34f, 52f, 96f, 118f), 90f, 180f, false, lineP(GOLD2, 14f))
        c.drawArc(RectF(160f, 52f, 222f, 118f), 270f, 180f, false, lineP(GOLD2, 14f))
        gloss(c, Path().apply {
            moveTo(74f, 34f); lineTo(182f, 34f)
            cubicTo(182f, 122f, 162f, 154f, 128f, 162f)
            cubicTo(94f, 154f, 74f, 122f, 74f, 34f)
            close()
        }, GOLD1, GOLD2, GOLDE, 6f)
        c.drawRect(114f, 160f, 142f, 196f, fillP().apply { color = GOLD2 })
        gloss(c, roundRect(80f, 194f, 176f, 226f, 8f), 0xFFFFCA28.toInt(), 0xFFB26A00.toInt(), GOLDE, 5f)
        c.drawPath(star5(128f, 92f, 26f, 11f), fillP().apply { color = 0xFFFFF8E1.toInt() })
        shine(c, 100f, 70f, 10f, 34f, 10f)
        if (spark) sparkles(c, f)
    }

    private fun medal(c: Canvas, rank: String, top: Int, bot: Int, edge: Int, ribbonA: Int, ribbonB: Int) {
        c.drawPath(poly(88f, 10f, 126f, 10f, 160f, 110f, 124f, 110f), fillP().apply { color = ribbonA })
        c.drawPath(poly(168f, 10f, 130f, 10f, 96f, 110f, 132f, 110f), fillP().apply { color = ribbonB })
        disc(c, 128f, 160f, 70f, top, bot, edge, 7f)
        c.drawCircle(128f, 160f, 52f, lineP(edge, 4f))
        fit(c, rank, 128f, 160f, 60f, edge, 84f)
        shine(c, 100f, 130f, 18f, 8f)
    }

    private fun ribbonTail(c: Canvas, cx: Float, y: Float, col: Int) {
        c.drawPath(poly(cx - 36f, y, cx - 6f, y, cx - 22f, y + 70f, cx - 40f, y + 52f), fillP().apply { color = col })
        c.drawPath(poly(cx + 36f, y, cx + 6f, y, cx + 22f, y + 70f, cx + 40f, y + 52f), fillP().apply { color = col })
    }

    private fun flame(c: Canvas, f: Int, outer: Int, inner: Int, core: Int) {
        val sx = 1f + 0.05f * ((f % 3) - 1)
        val sy = 1f + 0.07f * (((f + 1) % 3) - 1)
        c.save(); c.scale(sx, sy, 128f, 240f)
        val path = Path().apply {
            moveTo(128f, 16f)
            cubicTo(150f, 70f, 208f, 100f, 208f, 164f)
            cubicTo(208f, 216f, 168f, 242f, 128f, 242f)
            cubicTo(88f, 242f, 48f, 216f, 48f, 164f)
            cubicTo(48f, 122f, 88f, 100f, 100f, 66f)
            cubicTo(112f, 96f, 122f, 76f, 128f, 16f)
            close()
        }
        gloss(c, path, outer, 0xFFD32F2F.toInt(), 0xFF8E1B0E.toInt(), 5f)
        c.save(); c.scale(0.62f, 0.62f, 128f, 240f)
        c.drawPath(path, fillP().apply { color = inner })
        c.restore()
        c.save(); c.scale(0.32f, 0.32f, 128f, 240f)
        c.drawPath(path, fillP().apply { color = core })
        c.restore()
        c.restore()
    }

    private fun badge(c: Canvas, top: Int, bot: Int, edge: Int) {
        gloss(c, burst(128f, 128f, 108f, 92f, 14, 0f), top, bot, edge, 6f)
        c.drawCircle(128f, 128f, 76f, lineP(WHITE, 5f))
        c.drawPath(Path().apply { moveTo(86f, 130f); lineTo(116f, 160f); lineTo(172f, 96f) }, lineP(WHITE, 18f))
    }

    // ------------------------------------------------------------ achievement

    private fun achievement() {
        var id = 700
        add(id++, "Achieve", "Trophy", "trophy cup winner champion award win prize gold first place", art = { c, f -> trophy(c, f, false) })
        add(id++, "Achieve", "Trophy sparkle", "trophy cup winner champion award win prize sparkle shine gold", frames = 3, fps = 3f, art = { c, f -> trophy(c, f, true) })
        add(id++, "Achieve", "Gold medal", "gold medal first place winner 1st award champion", art = { c, _ -> medal(c, "1", GOLD1, GOLD2, GOLDE, 0xFFE53935.toInt(), 0xFF1E88E5.toInt()) })
        add(id++, "Achieve", "Silver medal", "silver medal second place 2nd award runner up", art = { c, _ -> medal(c, "2", SIL1, SIL2, SILE, 0xFFE53935.toInt(), 0xFF1E88E5.toInt()) })
        add(id++, "Achieve", "Bronze medal", "bronze medal third place 3rd award", art = { c, _ -> medal(c, "3", BRO1, BRO2, BROE, 0xFFE53935.toInt(), 0xFF1E88E5.toInt()) })
        add(id++, "Achieve", "Crown", "crown king queen royal gold winner best", live = 4, art = { c, _ ->
            gloss(c, poly(40f, 196f, 24f, 72f, 82f, 124f, 128f, 52f, 174f, 124f, 232f, 72f, 216f, 196f), GOLD1, GOLD2, GOLDE, 7f)
            c.drawRect(40f, 168f, 216f, 196f, fillP().apply { color = 0x33000000 })
            for (p in arrayOf(floatArrayOf(24f, 68f), floatArrayOf(128f, 46f), floatArrayOf(232f, 68f))) disc(c, p[0], p[1], 13f, GOLD1, GOLD2, GOLDE, 4f)
            disc(c, 128f, 150f, 15f, 0xFFFF8A80.toInt(), 0xFFD32F2F.toInt(), 0xFF7F0000.toInt(), 3f)
            disc(c, 82f, 160f, 11f, 0xFF90CAF9.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 3f)
            disc(c, 174f, 160f, 11f, 0xFFA5D6A7.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt(), 3f)
            shine(c, 96f, 98f, 14f, 6f)
        })
        add(id++, "Achieve", "Winner rosette", "rosette ribbon award winner first prize badge 1st", art = { c, _ ->
            ribbonTail(c, 128f, 150f, 0xFFD32F2F.toInt())
            gloss(c, burst(128f, 112f, 84f, 70f, 18, 0f), 0xFFFF8A80.toInt(), 0xFFD32F2F.toInt(), 0xFF7F0000.toInt(), 5f)
            disc(c, 128f, 112f, 52f, 0xFFFFF8E1.toInt(), 0xFFFFCA28.toInt(), GOLDE, 5f)
            fit(c, "1st", 128f, 112f, 62f, 0xFF7F0000.toInt(), 56f)
        })
        add(id++, "Achieve", "Number one", "number one 1 first best top rank winner badge", live = 4, art = { c, _ ->
            disc(c, 128f, 128f, 108f, GOLD1, GOLD2, GOLDE, 9f)
            c.drawCircle(128f, 128f, 84f, lineP(GOLDE, 5f))
            bigText(c, "#1", 128f, 130f, 140f, 110f, WHITE, GOLDE)
            shine(c, 90f, 60f, 36f, 14f)
        })
        add(id++, "Achieve", "Top rated", "top rated shield star best quality premium badge", art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(128f, 14f); lineTo(214f, 44f); lineTo(214f, 120f)
                cubicTo(214f, 180f, 170f, 220f, 128f, 242f)
                cubicTo(86f, 220f, 42f, 180f, 42f, 120f); lineTo(42f, 44f); close()
            }, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 7f)
            c.drawPath(star5(128f, 118f, 62f, 26f), fillP().apply { color = GOLD1 })
            c.drawPath(star5(128f, 118f, 62f, 26f), lineP(GOLDE, 4f))
        })
        add(id++, "Achieve", "Flame", "flame fire hot streak trending burning lit", frames = 3, fps = 6f, art = { c, f -> flame(c, f, 0xFFFFA726.toInt(), 0xFFFFD54F.toInt(), 0xFFFFFDE7.toInt()) })
        add(id++, "Achieve", "Blue flame", "blue flame fire cold hot intense gas", frames = 3, fps = 6f, art = { c, f -> flame(c, f, 0xFF42A5F5.toInt(), 0xFF80D8FF.toInt(), 0xFFFFFFFF.toInt()) })
        add(id++, "Achieve", "Party popper", "party popper confetti celebrate celebration congratulations birthday", frames = 3, fps = 4f, art = { c, f ->
            c.drawPath(poly(24f, 232f, 128f, 128f, 150f, 152f), fillP().apply { color = 0xFFFFB300.toInt() })
            c.drawPath(poly(24f, 232f, 128f, 128f, 150f, 152f), lineP(0xFFB26A00.toInt(), 5f))
            val cols = intArrayOf(0xFFE53935.toInt(), 0xFF1E88E5.toInt(), 0xFF43A047.toInt(), 0xFFFFD600.toInt(), 0xFFAB47BC.toInt(), 0xFFFF7043.toInt())
            for (i in 0 until 16) {
                val ang = -PI / 4 + (hz(i, 3) - 0.5f) * 1.8f
                val d = 50f + 90f * hz(i, 5) + f * 14f
                val x = (140f + d * cos(ang)).toFloat()
                val y = (140f + d * sin(ang)).toFloat()
                if (i % 3 == 0) c.drawCircle(x, y, 7f, fillP().apply { color = cols[i % 6] })
                else c.drawRect(x - 8f, y - 4f, x + 8f, y + 4f, fillP().apply { color = cols[i % 6] })
            }
        })
        add(id++, "Achieve", "Rocket", "rocket launch startup boost fast growth space ship", live = 7, frames = 3, fps = 6f, art = { c, f ->
            c.save(); c.rotate(45f, 128f, 128f)
            val fl = floatArrayOf(40f, 62f, 50f)[f]
            c.drawPath(Path().apply { moveTo(104f, 206f); lineTo(152f, 206f); lineTo(128f, 206f + fl); close() }, fillP().apply { color = 0xFFFF7043.toInt() })
            c.drawPath(Path().apply { moveTo(114f, 206f); lineTo(142f, 206f); lineTo(128f, 206f + fl * 0.6f); close() }, fillP().apply { color = 0xFFFFEB3B.toInt() })
            c.drawPath(poly(96f, 150f, 62f, 196f, 100f, 190f), fillP().apply { color = 0xFFD32F2F.toInt() })
            c.drawPath(poly(160f, 150f, 194f, 196f, 156f, 190f), fillP().apply { color = 0xFFD32F2F.toInt() })
            gloss(c, Path().apply { moveTo(128f, 20f); cubicTo(176f, 62f, 168f, 150f, 154f, 208f); lineTo(102f, 208f); cubicTo(88f, 150f, 80f, 62f, 128f, 20f); close() }, 0xFFFFFFFF.toInt(), 0xFFB0BEC5.toInt(), 0xFF607D8B.toInt(), 5f)
            c.drawPath(Path().apply { moveTo(128f, 20f); cubicTo(150f, 38f, 160f, 60f, 162f, 84f); lineTo(94f, 84f); cubicTo(96f, 60f, 106f, 38f, 128f, 20f); close() }, fillP().apply { color = 0xFFE53935.toInt() })
            disc(c, 128f, 122f, 20f, 0xFF81D4FA.toInt(), 0xFF0277BD.toInt(), 0xFF455A64.toInt(), 5f)
            c.restore()
        })
        add(id++, "Achieve", "Level up", "level up upgrade promotion rank game increase", live = 2, art = { c, _ ->
            gloss(c, poly(128f, 18f, 218f, 112f, 168f, 112f, 168f, 158f, 88f, 158f, 88f, 112f, 38f, 112f), 0xFF9CCC65.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt(), 6f)
            bigText(c, "LEVEL UP", 128f, 206f, 230f, 54f, 0xFFFFEE58.toInt(), 0xFF3E2723.toInt())
        })
        add(id++, "Achieve", "Thumbs up", "thumbs up like good approve ok great yes", live = 2, art = { c, _ ->
            gloss(c, roundRect(22f, 116f, 62f, 224f, 8f), 0xFF42A5F5.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 5f)
            gloss(c, roundRect(66f, 114f, 214f, 226f, 28f), YEL1, YEL2, YELE, 6f)
            c.save(); c.rotate(-8f, 110f, 90f)
            gloss(c, roundRect(80f, 30f, 128f, 130f, 22f), YEL1, YEL2, YELE, 6f)
            c.restore()
            for (i in 0 until 3) c.drawLine(130f, 150f + i * 26f, 200f, 150f + i * 26f, lineP(YELE, 4f))
        })
        add(id++, "Achieve", "Diamond", "diamond gem jewel premium rich luxury crystal", frames = 3, fps = 3f, art = { c, f ->
            gloss(c, poly(76f, 66f, 180f, 66f, 222f, 120f, 128f, 226f, 34f, 120f), 0xFF80DEEA.toInt(), 0xFF00ACC1.toInt(), 0xFF006064.toInt(), 6f)
            val q = lineP(0xCCFFFFFF.toInt(), 4f)
            c.drawLine(34f, 120f, 222f, 120f, q)
            c.drawLine(76f, 66f, 100f, 120f, q); c.drawLine(180f, 66f, 156f, 120f, q); c.drawLine(128f, 66f, 100f, 120f, q); c.drawLine(128f, 66f, 156f, 120f, q)
            c.drawLine(100f, 120f, 128f, 226f, q); c.drawLine(156f, 120f, 128f, 226f, q)
            val xs = floatArrayOf(60f, 200f, 128f)
            val ys = floatArrayOf(44f, 60f, 24f)
            c.drawPath(star4(xs[f], ys[f], 22f, 0.28f), fillP().apply { color = WHITE })
        })
        add(id++, "Achieve", "Verified badge", "verified badge blue tick check official trusted account", art = { c, _ -> badge(c, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt()) })
        add(id++, "Achieve", "Approved seal", "approved seal green check passed success done complete", art = { c, _ -> badge(c, 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt()) })
        add(id++, "Achieve", "Perfect 100", "perfect 100 score full marks top grade", live = 4, art = { c, _ ->
            bigText(c, "100", 128f, 118f, 236f, 150f, 0xFFFF5252.toInt(), 0xFF7F0000.toInt())
            c.drawPath(Path().apply { moveTo(40f, 196f); quadTo(128f, 182f, 216f, 196f) }, lineP(0xFFFF5252.toInt(), 12f))
            c.drawPath(Path().apply { moveTo(60f, 224f); quadTo(128f, 212f, 196f, 224f) }, lineP(0xFFFF5252.toInt(), 12f))
        })
        add(id++, "Achieve", "Fireworks", "fireworks celebrate new year party burst explosion sky", frames = 3, fps = 3f, art = { c, f ->
            val cols = intArrayOf(0xFFFF5252.toInt(), 0xFFFFD740.toInt(), 0xFF40C4FF.toInt())
            val cxs = floatArrayOf(84f, 176f, 128f)
            val cys = floatArrayOf(96f, 84f, 176f)
            for (k in 0 until 3) {
                val r = 18f + ((f + k) % 3) * 14f
                for (i in 0 until 12) {
                    val a = i * PI / 6
                    c.drawLine((cxs[k] + r * cos(a)).toFloat(), (cys[k] + r * sin(a)).toFloat(), (cxs[k] + (r + 26f) * cos(a)).toFloat(), (cys[k] + (r + 26f) * sin(a)).toFloat(), lineP(cols[k], 7f))
                }
                c.drawCircle(cxs[k], cys[k], 8f, fillP().apply { color = WHITE })
            }
        })
        add(id++, "Achieve", "Gold star", "gold star favourite best rating shine award", live = 4, art = { c, _ ->
            val p = star5(128f, 132f, 112f, 48f)
            gloss(c, p, GOLD1, GOLD2, GOLDE, 8f)
            shine(c, 100f, 84f, 22f, 8f, -30f)
        })
        add(id++, "Achieve", "Five stars", "five stars rating review 5 star excellent stars", frames = 5, fps = 2f, art = { c, f ->
            val filled = if (f == 0) 5 else f
            for (i in 0 until 5) {
                val p = star5(32f + i * 48f, 128f, 26f, 11f)
                if (i < filled) { c.drawPath(p, fillP().apply { color = 0xFFFFC107.toInt() }); c.drawPath(p, lineP(GOLDE, 3f)) }
                else { c.drawPath(p, fillP().apply { color = 0x33FFFFFF }); c.drawPath(p, lineP(0xFFB0BEC5.toInt(), 3f)) }
            }
        })
        add(id++, "Achieve", "Podium", "podium winners first second third ranking leaderboard top three", art = { c, _ ->
            gloss(c, roundRect(88f, 90f, 168f, 226f, 4f), GOLD1, GOLD2, GOLDE, 5f)
            gloss(c, roundRect(18f, 130f, 92f, 226f, 4f), SIL1, SIL2, SILE, 5f)
            gloss(c, roundRect(164f, 156f, 238f, 226f, 4f), BRO1, BRO2, BROE, 5f)
            fit(c, "1", 128f, 150f, 40f, GOLDE, 64f)
            fit(c, "2", 55f, 176f, 30f, SILE, 48f)
            fit(c, "3", 201f, 190f, 30f, BROE, 44f)
            c.drawPath(star5(128f, 50f, 30f, 12f), fillP().apply { color = 0xFFFFC107.toInt() })
        })
        add(id++, "Achieve", "Bullseye hit", "bullseye dart hit target goal aim accuracy success", art = { c, _ ->
            val cols = intArrayOf(0xFFE53935.toInt(), WHITE, 0xFFE53935.toInt(), WHITE, 0xFFE53935.toInt())
            for (i in 0 until 5) c.drawCircle(120f, 136f, 100f - i * 20f, fillP().apply { color = cols[i] })
            c.drawCircle(120f, 136f, 100f, lineP(0xFF7F0000.toInt(), 5f))
            c.drawLine(120f, 136f, 214f, 40f, lineP(0xFF455A64.toInt(), 9f))
            c.drawPath(poly(204f, 28f, 236f, 24f, 232f, 56f, 220f, 44f), fillP().apply { color = 0xFF1E88E5.toInt() })
        })
        add(id++, "Achieve", "XP bar", "xp bar progress level experience loading game points", frames = 4, fps = 2f, art = { c, f ->
            val p = floatArrayOf(1f, 0.3f, 0.55f, 0.8f)[f]
            gloss(c, roundRect(16f, 92f, 240f, 164f, 36f), 0xFF455A64.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt(), 6f)
            gloss(c, roundRect(26f, 102f, 26f + 204f * p, 154f, 26f), 0xFFC6FF00.toInt(), 0xFF43A047.toInt(), 0xFF1B5E20.toInt(), 3f)
            bigText(c, "XP", 128f, 128f, 60f, 44f, WHITE, 0xFF263238.toInt())
        })
        add(id++, "Achieve", "WIN text", "win text victory winner game banner success", live = 2, art = { c, _ -> bigText(c, "WIN!", 128f, 128f, 240f, 130f, 0xFFFFEE58.toInt(), 0xFF3E2723.toInt()) })
        add(id++, "Achieve", "Champion banner", "champion banner ribbon winner best title", art = { c, _ ->
            c.drawPath(poly(6f, 104f, 54f, 104f, 54f, 190f, 6f, 190f, 30f, 147f), fillP().apply { color = 0xFF8E1B0E.toInt() })
            c.drawPath(poly(250f, 104f, 202f, 104f, 202f, 190f, 250f, 190f, 226f, 147f), fillP().apply { color = 0xFF8E1B0E.toInt() })
            gloss(c, roundRect(36f, 86f, 220f, 172f, 8f), 0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 5f)
            fit(c, "CHAMPION", 128f, 128f, 170f, WHITE, 40f)
        })
        add(id++, "Achieve", "Laurel wreath", "laurel wreath victory olive branch honour classic winner", art = { c, _ ->
            for (side in 0..1) {
                val dir = if (side == 0) 1f else -1f
                for (i in 0 until 9) {
                    val t = i / 8f
                    val a = 100f + t * 150f
                    val x = 128f - dir * (84f * sin(Math.toRadians(a.toDouble()))).toFloat()
                    val y = 128f - (84f * cos(Math.toRadians(a.toDouble()))).toFloat()
                    c.save(); c.rotate(dir * (a - 20f), x, y)
                    c.drawOval(RectF(x - 11f, y - 26f, x + 11f, y + 26f), fillP().apply { color = if (i % 2 == 0) 0xFF66BB6A.toInt() else 0xFF2E7D32.toInt() })
                    c.restore()
                }
            }
        })
        add(id++, "Achieve", "Mission complete", "mission complete stamp done finished task success cleared", art = { c, _ ->
            c.save(); c.rotate(-10f, 128f, 128f)
            c.drawRoundRect(RectF(14f, 78f, 242f, 178f), 18f, 18f, lineP(0xFF2E7D32.toInt(), 10f))
            fit(c, "MISSION", 128f, 108f, 196f, 0xFF2E7D32.toInt(), 52f)
            fit(c, "COMPLETE", 128f, 152f, 196f, 0xFF2E7D32.toInt(), 52f)
            c.restore()
        })
        add(id++, "Achieve", "Bonus coins", "bonus coins reward plus 100 points gold earn", frames = 3, fps = 3f, art = { c, f ->
            for (i in 0 until 3) {
                val y = 170f - i * 30f - f * 4f
                disc(c, 128f, y, 62f, GOLD1, GOLD2, GOLDE, 5f)
            }
            bigText(c, "+100", 128f, 92f, 150f, 66f, WHITE, GOLDE)
        })
        add(id++, "Achieve", "Achievement unlocked", "achievement unlocked trophy game badge reward new", art = { c, _ ->
            gloss(c, roundRect(10f, 78f, 246f, 178f, 24f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 5f)
            disc(c, 62f, 128f, 36f, GOLD1, GOLD2, GOLDE, 5f)
            c.drawPath(star5(62f, 128f, 22f, 9f), fillP().apply { color = WHITE })
            fit(c, "ACHIEVEMENT", 160f, 108f, 130f, WHITE, 28f)
            fit(c, "UNLOCKED", 160f, 148f, 130f, GOLD1, 34f)
        })
    }

    // ------------------------------------------------------------ faces

    private fun head(c: Canvas, top: Int = YEL1, bot: Int = YEL2, edge: Int = YELE) {
        disc(c, 128f, 128f, 108f, top, bot, edge, 7f)
        shine(c, 92f, 64f, 42f, 16f)
    }

    private fun oval(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), fillP().apply { this.color = color })
    }

    private fun eye(c: Canvas, cx: Float, cy: Float, rx: Float = 12f, ry: Float = 17f, color: Int = BROWN) {
        oval(c, cx, cy, rx, ry, color)
        oval(c, cx - rx * 0.3f, cy - ry * 0.4f, rx * 0.32f, ry * 0.26f, WHITE)
    }

    private fun eyes(c: Canvas, open: Boolean = true, dx: Float = 42f, y: Float = 104f) {
        if (open) { eye(c, 128f - dx, y); eye(c, 128f + dx, y) } else { shut(c, 128f - dx, y); shut(c, 128f + dx, y) }
    }

    private fun shut(c: Canvas, cx: Float, cy: Float) = c.drawLine(cx - 16f, cy + 4f, cx + 16f, cy + 4f, lineP(BROWN, 9f))

    private fun happyEye(c: Canvas, cx: Float, cy: Float, w: Float = 18f) {
        c.drawArc(RectF(cx - w, cy - w, cx + w, cy + w), 200f, 140f, false, lineP(BROWN, 9f))
    }

    private fun smile(c: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        c.drawArc(RectF(cx - w, cy - h, cx + w, cy + h), 20f, 140f, false, lineP(BROWN, 9f))
    }

    private fun frown(c: Canvas, cx: Float, cy: Float, w: Float, h: Float) {
        c.drawArc(RectF(cx - w, cy, cx + w, cy + 2 * h), 200f, 140f, false, lineP(BROWN, 9f))
    }

    private fun line(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, w: Float = 9f) = c.drawLine(x0, y0, x1, y1, lineP(BROWN, w))

    private fun grin(c: Canvas, cx: Float, cy: Float, w: Float, h: Float, teeth: Boolean = true, tongue: Boolean = false) {
        val p = Path().apply { moveTo(cx - w, cy - h * 0.2f); lineTo(cx + w, cy - h * 0.2f); arcTo(RectF(cx - w, cy - h, cx + w, cy + h), 0f, 180f); close() }
        c.drawPath(p, fillP().apply { color = 0xFF5D1F0E.toInt() })
        c.save(); c.clipPath(p)
        if (teeth) c.drawRect(cx - w, cy - h * 0.2f, cx + w, cy + h * 0.22f, fillP().apply { color = WHITE })
        if (tongue) oval(c, cx, cy + h * 0.95f, w * 0.5f, h * 0.5f, 0xFFFF6F61.toInt())
        c.restore()
        c.drawPath(p, lineP(BROWN, 7f))
    }

    private fun openMouth(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float) {
        oval(c, cx, cy, rx, ry, 0xFF5D1F0E.toInt())
        oval(c, cx, cy + ry * 0.45f, rx * 0.6f, ry * 0.4f, 0xFFFF6F61.toInt())
        c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), lineP(BROWN, 6f))
    }

    private fun tear(c: Canvas, x: Float, y: Float, s: Float = 1f) {
        val p = Path().apply {
            moveTo(x, y - 18f * s)
            cubicTo(x + 4f * s, y - 6f * s, x + 14f * s, y + 2f * s, x + 14f * s, y + 12f * s)
            cubicTo(x + 14f * s, y + 24f * s, x - 14f * s, y + 24f * s, x - 14f * s, y + 12f * s)
            cubicTo(x - 14f * s, y + 2f * s, x - 4f * s, y - 6f * s, x, y - 18f * s)
            close()
        }
        c.drawPath(p, fillP().apply { color = 0xFF4FC3F7.toInt() })
        c.drawPath(p, lineP(0xFF0277BD.toInt(), 3f))
    }

    private fun sweat(c: Canvas, x: Float, y: Float) = tear(c, x, y, 0.9f)

    private fun blush(c: Canvas) {
        oval(c, 50f, 142f, 16f, 10f, 0x55E53935)
        oval(c, 206f, 142f, 16f, 10f, 0x55E53935)
    }

    private fun faces() {
        var id = 760
        val cat = "Faces"
        add(id++, cat, "Smile", "smile happy face emoji friendly nice blink", frames = 4, fps = 3f, art = { c, f -> head(c); eyes(c, f != 3); smile(c, 128f, 140f, 56f, 36f) })
        add(id++, cat, "Big grin", "grin big smile happy teeth face emoji excited", art = { c, _ -> head(c); eyes(c); grin(c, 128f, 140f, 62f, 56f) })
        add(id++, cat, "Laugh", "laugh lol funny haha laughing face emoji", frames = 2, fps = 4f, art = { c, f ->
            head(c)
            happyEye(c, 86f, 104f); happyEye(c, 170f, 104f)
            grin(c, 128f, 138f + f * 3f, 66f, 60f + f * 4f)
        })
        add(id++, cat, "Tears of joy", "tears of joy lol laughing crying funny face emoji haha", frames = 3, fps = 4f, art = { c, f ->
            head(c)
            happyEye(c, 84f, 100f); happyEye(c, 172f, 100f)
            grin(c, 128f, 140f, 64f, 58f)
            tear(c, 52f, 124f + f * 6f); tear(c, 204f, 124f + f * 6f)
        })
        add(id++, cat, "Wink", "wink flirt joke face emoji playful", art = { c, _ -> head(c); eye(c, 86f, 104f); happyEye(c, 170f, 108f); smile(c, 128f, 140f, 56f, 36f) })
        add(id++, cat, "Heart eyes", "heart eyes love adore crush face emoji", live = 4, art = { c, _ ->
            head(c)
            c.drawPath(StickerArt.heartPath(84f, 106f, 0.25f), fillP().apply { color = 0xFFE53935.toInt() })
            c.drawPath(StickerArt.heartPath(172f, 106f, 0.25f), fillP().apply { color = 0xFFE53935.toInt() })
            grin(c, 128f, 146f, 52f, 44f)
        })
        add(id++, cat, "Star eyes", "star eyes wow amazed starstruck excited face emoji", frames = 2, fps = 3f, art = { c, f ->
            head(c)
            c.drawPath(star5(84f, 106f, 26f + f * 4f, 11f), fillP().apply { color = 0xFFFF6F00.toInt() })
            c.drawPath(star5(172f, 106f, 26f + f * 4f, 11f), fillP().apply { color = 0xFFFF6F00.toInt() })
            grin(c, 128f, 146f, 52f, 44f)
        })
        add(id++, cat, "Cool", "cool sunglasses boss awesome face emoji confident", art = { c, _ ->
            head(c)
            gloss(c, roundRect(36f, 82f, 120f, 128f, 18f), 0xFF455A64.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 4f)
            gloss(c, roundRect(136f, 82f, 220f, 128f, 18f), 0xFF455A64.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 4f)
            line(c, 120f, 94f, 136f, 94f, 8f)
            smile(c, 128f, 150f, 52f, 28f)
        })
        add(id++, cat, "Nerd", "nerd glasses smart geek study clever face emoji", art = { c, _ ->
            head(c)
            c.drawCircle(86f, 106f, 32f, fillP().apply { color = 0x66FFFFFF })
            c.drawCircle(170f, 106f, 32f, fillP().apply { color = 0x66FFFFFF })
            c.drawCircle(86f, 106f, 32f, lineP(0xFF263238.toInt(), 7f)); c.drawCircle(170f, 106f, 32f, lineP(0xFF263238.toInt(), 7f))
            line(c, 118f, 104f, 138f, 104f, 7f)
            eye(c, 86f, 108f, 9f, 12f); eye(c, 170f, 108f, 9f, 12f)
            grin(c, 128f, 152f, 40f, 30f)
            c.drawRect(112f, 152f, 124f, 170f, fillP().apply { color = WHITE })
        })
        add(id++, cat, "Thinking", "thinking hmm wonder think question face emoji idea", frames = 2, fps = 2f, art = { c, f ->
            head(c)
            eye(c, 86f, 108f); eye(c, 170f, 108f)
            line(c, 62f, 80f, 108f, 74f + f * 4f); line(c, 148f, 80f, 192f, 74f)
            line(c, 96f, 156f, 150f, 150f)
            oval(c, 152f, 176f, 22f, 26f, YEL2); c.drawOval(RectF(130f, 150f, 174f, 202f), lineP(YELE, 5f))
        })
        add(id++, cat, "Shocked", "shocked surprised wow omg gasp amazed face emoji", live = 5, art = { c, _ ->
            head(c)
            eye(c, 86f, 98f, 15f, 21f); eye(c, 170f, 98f, 15f, 21f)
            line(c, 62f, 62f, 108f, 56f); line(c, 148f, 56f, 192f, 62f)
            openMouth(c, 128f, 162f, 22f, 30f)
        })
        add(id++, cat, "Angry", "angry mad furious rage annoyed face emoji", live = 5, art = { c, _ ->
            head(c, 0xFFFF8A65.toInt(), 0xFFD84315.toInt(), 0xFF7F1D0A.toInt())
            eye(c, 86f, 110f, 11f, 14f); eye(c, 170f, 110f, 11f, 14f)
            line(c, 58f, 70f, 108f, 92f, 12f); line(c, 198f, 70f, 148f, 92f, 12f)
            frown(c, 128f, 150f, 48f, 22f)
        })
        add(id++, cat, "Crying", "crying sad tear cry upset face emoji", frames = 3, fps = 3f, art = { c, f ->
            head(c)
            eye(c, 86f, 106f); eye(c, 170f, 106f)
            line(c, 62f, 80f, 106f, 70f); line(c, 150f, 70f, 194f, 80f)
            frown(c, 128f, 150f, 44f, 20f)
            tear(c, 70f, 134f + f * 12f); tear(c, 186f, 134f + f * 12f)
        })
        add(id++, cat, "Sobbing", "sobbing loudly crying sad tears streaming bawling face emoji", frames = 3, fps = 4f, art = { c, f ->
            head(c)
            shut(c, 86f, 104f); shut(c, 170f, 104f)
            openMouth(c, 128f, 156f, 34f, 28f)
            for (k in 0 until 3) { tear(c, 62f, 130f + ((f + k) % 3) * 26f, 0.9f); tear(c, 194f, 130f + ((f + k) % 3) * 26f, 0.9f) }
        })
        add(id++, cat, "Sad", "sad unhappy down disappointed upset face emoji", art = { c, _ ->
            head(c)
            eye(c, 86f, 108f); eye(c, 170f, 108f)
            line(c, 62f, 76f, 108f, 90f); line(c, 194f, 76f, 148f, 90f)
            frown(c, 128f, 152f, 46f, 22f)
        })
        add(id++, cat, "Sleepy", "sleepy tired sleep zzz bed night face emoji", frames = 3, fps = 2f, live = 7, art = { c, f ->
            head(c)
            shut(c, 86f, 108f); shut(c, 170f, 108f)
            oval(c, 128f, 156f, 14f, 10f, 0xFF5D1F0E.toInt())
            val s = 1f + 0.2f * f
            fit(c, "Z", 206f, 56f, 40f * s, 0xFF1E88E5.toInt(), 44f * s)
            fit(c, "z", 232f, 28f, 24f, 0xFF64B5F6.toInt(), 30f)
        })
        add(id++, cat, "Sick", "sick ill unwell green nausea face emoji", art = { c, _ ->
            head(c, 0xFFC5E1A5.toInt(), 0xFF7CB342.toInt(), 0xFF33691E.toInt())
            eye(c, 86f, 106f, 12f, 12f); eye(c, 170f, 106f, 12f, 12f)
            line(c, 62f, 80f, 108f, 88f); line(c, 194f, 80f, 148f, 88f)
            c.drawPath(Path().apply { moveTo(80f, 160f); quadTo(104f, 140f, 128f, 160f); quadTo(152f, 180f, 176f, 160f) }, lineP(BROWN, 9f))
        })
        add(id++, cat, "Hot", "hot sweating heat summer boiling face emoji", frames = 2, fps = 3f, art = { c, f ->
            head(c, 0xFFFF8A65.toInt(), 0xFFE53935.toInt(), 0xFF7F1D0A.toInt())
            eye(c, 86f, 104f); eye(c, 170f, 104f)
            grin(c, 128f, 148f, 38f, 38f, false, true)
            sweat(c, 40f, 70f + f * 8f); sweat(c, 218f, 90f + f * 6f)
        })
        add(id++, cat, "Freezing", "freezing cold ice frozen winter shiver face emoji", frames = 2, fps = 6f, art = { c, f ->
            head(c, 0xFFE1F5FE.toInt(), 0xFF4FC3F7.toInt(), 0xFF0277BD.toInt())
            eye(c, 86f, 106f); eye(c, 170f, 106f)
            val o = if (f == 0) -3f else 3f
            c.drawPath(Path().apply { moveTo(86f + o, 156f); lineTo(104f - o, 146f); lineTo(122f + o, 156f); lineTo(140f - o, 146f); lineTo(158f + o, 156f); lineTo(170f - o, 148f) }, lineP(BROWN, 8f))
            fit(c, "brr", 214f, 40f, 50f, 0xFF0277BD.toInt(), 30f)
        })
        add(id++, cat, "Devil", "devil evil naughty mischief horns purple face emoji", art = { c, _ ->
            c.drawPath(poly(52f, 70f, 40f, 12f, 100f, 40f), fillP().apply { color = 0xFFB71C1C.toInt() })
            c.drawPath(poly(204f, 70f, 216f, 12f, 156f, 40f), fillP().apply { color = 0xFFB71C1C.toInt() })
            head(c, 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt())
            eye(c, 86f, 108f, 11f, 14f); eye(c, 170f, 108f, 11f, 14f)
            line(c, 58f, 76f, 108f, 94f, 11f); line(c, 198f, 76f, 148f, 94f, 11f)
            grin(c, 128f, 146f, 52f, 40f)
        })
        add(id++, cat, "Angel", "angel halo innocent good holy face emoji", live = 7, art = { c, _ ->
            c.drawOval(RectF(68f, 2f, 188f, 34f), lineP(0xFFFFC107.toInt(), 10f))
            head(c)
            happyEye(c, 86f, 112f); happyEye(c, 170f, 112f)
            smile(c, 128f, 140f, 48f, 30f)
            blush(c)
        })
        add(id++, cat, "Money face", "money face rich cash dollar greedy profit face emoji", art = { c, _ ->
            head(c)
            fit(c, "$", 86f, 104f, 40f, 0xFF1B5E20.toInt(), 52f); fit(c, "$", 170f, 104f, 40f, 0xFF1B5E20.toInt(), 52f)
            grin(c, 128f, 140f, 56f, 48f, true, false)
            c.drawPath(Path().apply { addOval(RectF(112f, 172f, 168f, 214f), Path.Direction.CW) }, fillP().apply { color = 0xFF66BB6A.toInt() })
        })
        add(id++, cat, "Party face", "party face birthday celebrate hat fun face emoji", art = { c, _ ->
            head(c)
            c.drawPath(poly(128f, -4f, 82f, 54f, 174f, 54f), fillP().apply { color = 0xFFAB47BC.toInt() })
            c.drawCircle(128f, 0f, 12f, fillP().apply { color = 0xFFFFEE58.toInt() })
            happyEye(c, 86f, 112f); happyEye(c, 170f, 112f)
            grin(c, 128f, 146f, 52f, 44f)
        })
        add(id++, cat, "Silly", "silly zany tongue out crazy goofy playful face emoji", frames = 2, fps = 3f, art = { c, f ->
            head(c)
            eye(c, 86f, 104f, 13f, 17f); eye(c, 170f, 100f, 20f, 24f)
            line(c, 84f, 148f, 172f, 148f)
            oval(c, 128f, 172f + f * 4f, 20f, 26f, 0xFFFF6F61.toInt())
            c.drawOval(RectF(108f, 148f, 148f, 198f + f * 8f), lineP(BROWN, 5f))
        })
        add(id++, cat, "Kiss", "kiss love blow kiss heart face emoji mwah", frames = 3, fps = 3f, art = { c, f ->
            head(c)
            eye(c, 86f, 104f); happyEye(c, 170f, 108f)
            oval(c, 128f, 150f, 12f, 10f, 0xFFE53935.toInt())
            c.drawPath(StickerArt.heartPath(206f + f * 8f, 128f - f * 12f, 0.12f + 0.03f * f), fillP().apply { color = 0xFFE53935.toInt() })
        })
        add(id++, cat, "Neutral", "neutral meh blank straight face emoji nothing", art = { c, _ -> head(c); eyes(c); line(c, 88f, 156f, 168f, 156f) })
        add(id++, cat, "Confused", "confused puzzled unsure what huh question face emoji", live = 3, art = { c, _ ->
            head(c)
            eye(c, 86f, 108f); eye(c, 170f, 108f)
            line(c, 62f, 84f, 108f, 76f); line(c, 148f, 70f, 194f, 84f)
            c.drawPath(Path().apply { moveTo(88f, 156f); quadTo(108f, 144f, 128f, 156f); quadTo(148f, 168f, 168f, 154f) }, lineP(BROWN, 9f))
        })
        add(id++, cat, "Worried", "worried nervous anxious scared sweat stress face emoji", frames = 2, fps = 3f, art = { c, f ->
            head(c)
            eye(c, 86f, 108f); eye(c, 170f, 108f)
            line(c, 62f, 82f, 108f, 68f); line(c, 194f, 82f, 148f, 68f)
            frown(c, 128f, 152f, 40f, 18f)
            sweat(c, 214f, 70f + f * 10f)
        })
        add(id++, cat, "Pleading", "pleading puppy eyes please begging cute face emoji", art = { c, _ ->
            head(c)
            oval(c, 86f, 110f, 22f, 26f, BROWN); oval(c, 170f, 110f, 22f, 26f, BROWN)
            oval(c, 80f, 100f, 9f, 9f, WHITE); oval(c, 164f, 100f, 9f, 9f, WHITE); oval(c, 94f, 122f, 5f, 5f, WHITE); oval(c, 178f, 122f, 5f, 5f, WHITE)
            line(c, 62f, 76f, 108f, 68f); line(c, 194f, 76f, 148f, 68f)
            frown(c, 128f, 160f, 24f, 10f)
        })
        add(id++, cat, "Eye roll", "eye roll whatever bored annoyed sarcasm face emoji", frames = 3, fps = 3f, art = { c, f ->
            head(c)
            val dx = floatArrayOf(0f, 7f, -7f)[f]
            for (cx in floatArrayOf(86f, 170f)) {
                oval(c, cx, 102f, 22f, 22f, WHITE); c.drawOval(RectF(cx - 22f, 80f, cx + 22f, 124f), lineP(BROWN, 4f))
                oval(c, cx + dx, 86f, 9f, 9f, BROWN)
            }
            line(c, 90f, 156f, 166f, 156f)
        })
        add(id++, cat, "Mask", "mask medical covid sick hygiene safe face emoji", art = { c, _ ->
            head(c)
            eyes(c)
            gloss(c, roundRect(54f, 128f, 202f, 200f, 24f), 0xFFE3F2FD.toInt(), 0xFF90CAF9.toInt(), 0xFF1565C0.toInt(), 4f)
            for (i in 0 until 3) c.drawLine(66f, 146f + i * 16f, 190f, 146f + i * 16f, lineP(0xFF64B5F6.toInt(), 3f))
        })
        add(id++, cat, "Mind blown", "mind blown explode shocked amazing wow face emoji boom", frames = 3, fps = 4f, art = { c, f ->
            head(c)
            eye(c, 86f, 120f, 14f, 18f); eye(c, 170f, 120f, 14f, 18f)
            openMouth(c, 128f, 176f, 20f, 24f)
            gloss(c, burst(128f, 38f, 44f + f * 6f, 22f, 8, f * 0.2f), 0xFFFFEE58.toInt(), 0xFFFF6F00.toInt(), 0xFFB23C00.toInt(), 4f)
        })
        add(id++, cat, "Ghost", "ghost halloween spooky boo scary spirit", live = 7, art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(40f, 232f); lineTo(40f, 110f)
                cubicTo(40f, 30f, 216f, 30f, 216f, 110f); lineTo(216f, 232f)
                lineTo(190f, 206f); lineTo(165f, 232f); lineTo(140f, 206f); lineTo(115f, 232f); lineTo(90f, 206f); lineTo(65f, 232f); close()
            }, 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 6f)
            eye(c, 98f, 108f, 13f, 20f); eye(c, 158f, 108f, 13f, 20f)
            oval(c, 128f, 156f, 18f, 24f, 0xFF455A64.toInt())
        })
        add(id++, cat, "Robot", "robot bot ai machine tech android face emoji", frames = 2, fps = 2f, art = { c, f ->
            line(c, 128f, 14f, 128f, 44f, 8f); c.drawCircle(128f, 14f, 10f, fillP().apply { color = if (f == 0) 0xFFFF5252.toInt() else 0xFFFFCDD2.toInt() })
            gloss(c, roundRect(36f, 44f, 220f, 214f, 36f), 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 7f)
            c.drawRoundRect(RectF(60f, 82f, 196f, 140f), 20f, 20f, fillP().apply { color = 0xFF263238.toInt() })
            c.drawCircle(98f, 111f, 15f, fillP().apply { color = 0xFF00E5FF.toInt() }); c.drawCircle(158f, 111f, 15f, fillP().apply { color = 0xFF00E5FF.toInt() })
            for (i in 0 until 5) c.drawRect(78f + i * 26f, 164f, 92f + i * 26f, 190f, fillP().apply { color = WHITE })
            c.drawRect(78f, 164f, 196f, 190f, lineP(0xFF37474F.toInt(), 4f))
        })
        add(id++, cat, "Alien", "alien ufo space extraterrestrial green creature face emoji", art = { c, _ ->
            gloss(c, Path().apply { moveTo(128f, 238f); cubicTo(50f, 200f, 20f, 120f, 40f, 66f); cubicTo(70f, 8f, 186f, 8f, 216f, 66f); cubicTo(236f, 120f, 206f, 200f, 128f, 238f); close() }, 0xFFB9F6CA.toInt(), 0xFF00C853.toInt(), 0xFF007E33.toInt(), 6f)
            c.save(); c.rotate(-20f, 80f, 112f); oval(c, 80f, 112f, 30f, 46f, 0xFF1B1B1B.toInt()); c.restore()
            c.save(); c.rotate(20f, 176f, 112f); oval(c, 176f, 112f, 30f, 46f, 0xFF1B1B1B.toInt()); c.restore()
            oval(c, 70f, 98f, 7f, 10f, 0x88FFFFFF.toInt()); oval(c, 166f, 98f, 7f, 10f, 0x88FFFFFF.toInt())
            smile(c, 128f, 184f, 22f, 10f)
        })
        add(id++, cat, "Skull", "skull dead death danger halloween bones pirate", art = { c, _ ->
            gloss(c, Path().apply { moveTo(56f, 150f); cubicTo(14f, 100f, 40f, 16f, 128f, 16f); cubicTo(216f, 16f, 242f, 100f, 200f, 150f); lineTo(190f, 210f); lineTo(66f, 210f); close() }, 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt(), 6f)
            oval(c, 88f, 116f, 26f, 30f, 0xFF263238.toInt()); oval(c, 168f, 116f, 26f, 30f, 0xFF263238.toInt())
            c.drawPath(poly(128f, 140f, 116f, 168f, 140f, 168f), fillP().apply { color = 0xFF263238.toInt() })
            for (i in 0 until 4) c.drawLine(88f + i * 26f, 184f, 88f + i * 26f, 210f, lineP(0xFF546E7A.toInt(), 5f))
        })
    }
}
