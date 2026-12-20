package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import com.loloapps.flowedit.StickerArt.burst
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.heartPath
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerBank.fit
import com.loloapps.flowedit.StickerBank.roundRect
import com.loloapps.flowedit.StickerBank4.bigText
import com.loloapps.flowedit.StickerBank4.disc
import com.loloapps.flowedit.StickerBank4.poly
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Fifth part of the sticker bank: callout tags, symbols, hands and everyday objects. */
object StickerBank5 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    private class Pal(val top: Int, val bot: Int, val edge: Int)

    private val WHITE = Color.WHITE
    private val BROWN = 0xFF4E2A0B.toInt()
    private val YEL1 = 0xFFFFEE58.toInt()
    private val YEL2 = 0xFFFFB300.toInt()
    private val YELE = 0xFFB26A00.toInt()
    private val RED = Pal(0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt())
    private val GREEN = Pal(0xFF66BB6A.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt())
    private val BLUE = Pal(0xFF42A5F5.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt())
    private val ORANGE = Pal(0xFFFFA726.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt())
    private val PURPLE = Pal(0xFFAB47BC.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt())
    private val DARK = Pal(0xFF607D8B.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt())
    private val TEAL = Pal(0xFF26C6DA.toInt(), 0xFF00838F.toInt(), 0xFF004D40.toInt())
    private val PINK = Pal(0xFFF06292.toInt(), 0xFFC2185B.toInt(), 0xFF7B0F3B.toInt())

    init {
        tags()
        bursts()
        symbols()
        hands()
        objects()
        waves()
    }

    // ------------------------------------------------------------ callouts

    private fun tag(c: Canvas, text: String, p: Pal) {
        gloss(c, roundRect(10f, 78f, 246f, 178f, 26f), p.top, p.bot, p.edge, 7f)
        shine(c, 80f, 96f, 40f, 8f, 0f)
        bigText(c, text, 128f, 130f, 206f, 70f, WHITE, p.edge)
    }

    private fun burstTag(c: Canvas, text: String, p: Pal, f: Int) {
        val r = if (f == 1) 118f else 108f
        gloss(c, burst(128f, 128f, r, r * 0.74f, 12, 0f), p.top, p.bot, p.edge, 6f)
        bigText(c, text, 128f, 128f, 150f, 64f, WHITE, p.edge)
    }

    private fun tags() {
        var id = 800
        val list = listOf(
            Triple("NEW", RED, "new fresh latest"), Triple("HOT", ORANGE, "hot trending popular"),
            Triple("SALE", RED, "sale discount offer deal"), Triple("FREE", GREEN, "free gift no cost"),
            Triple("TIP", BLUE, "tip hint advice trick"), Triple("NOTE", TEAL, "note remember important"),
            Triple("FACT", BLUE, "fact true information"), Triple("MYTH", PURPLE, "myth false belief"),
            Triple("TRUE", GREEN, "true correct right"), Triple("FALSE", RED, "false wrong incorrect"),
            Triple("REAL", GREEN, "real genuine authentic"), Triple("FAKE", RED, "fake false counterfeit"),
            Triple("FYI", DARK, "fyi for your information"), Triple("PART 1", BLUE, "part one 1 episode series"),
            Triple("PART 2", BLUE, "part two 2 episode series"), Triple("PART 3", BLUE, "part three 3 episode series"),
            Triple("DAY 1", ORANGE, "day one 1 diary"), Triple("STEP 1", TEAL, "step one 1 tutorial how to"),
            Triple("WATCH", RED, "watch look see video"), Triple("NEXT", PURPLE, "next coming soon continue"),
            Triple("TOP 10", ORANGE, "top ten 10 list best ranking"), Triple("LIVE", RED, "live stream broadcast now"),
            Triple("4K", DARK, "4k quality ultra hd video"), Triple("HD", DARK, "hd quality high definition video"),
            Triple("PRO", PURPLE, "pro premium professional"), Triple("VS", PINK, "versus vs battle compare"),
            Triple("YES", GREEN, "yes agree correct ok"), Triple("NO", RED, "no disagree wrong")
        )
        val pulse = setOf("NEW", "HOT", "SALE", "LIVE", "WATCH")
        for ((t, p, k) in list) {
            add(id++, "Callout", "Tag $t", "tag label sticker banner $k", live = if (t in pulse) 4 else 0, art = { c, _ -> tag(c, t, p) })
        }
    }

    private fun bursts() {
        var id = 840
        val list = listOf(
            Triple("WOW!", ORANGE, "wow amazing surprise"), Triple("BOOM!", RED, "boom explosion bang comic"),
            Triple("POW!", PURPLE, "pow punch hit comic"), Triple("ZAP!", BLUE, "zap electric shock comic"),
            Triple("NEW!", GREEN, "new fresh latest"), Triple("SALE!", RED, "sale discount offer deal"),
            Triple("HOT!", ORANGE, "hot trending popular"), Triple("OMG!", PINK, "omg oh my god shocked"),
            Triple("BAM!", TEAL, "bam hit comic crash"), Triple("OOPS!", DARK, "oops mistake sorry error")
        )
        for ((t, p, k) in list) {
            add(id++, "Callout", "Burst $t", "burst starburst comic sticker $k", frames = 2, fps = 3f, art = { c, f -> burstTag(c, t, p, f) })
        }
    }

    // ------------------------------------------------------------ symbols

    private fun badge(c: Canvas, p: Pal) {
        disc(c, 128f, 128f, 108f, p.top, p.bot, p.edge, 8f)
        shine(c, 92f, 62f, 40f, 14f)
    }

    private fun tick(c: Canvas, s: Float) {
        c.save(); c.scale(s, s, 128f, 128f)
        badge(c, GREEN)
        c.drawPath(Path().apply { moveTo(74f, 132f); lineTo(114f, 172f); lineTo(184f, 88f) }, lineP(WHITE, 24f))
        c.restore()
    }

    private fun glyph(c: Canvas, p: Pal, s: String, size: Float = 150f) {
        badge(c, p)
        fit(c, s, 128f, 134f, 100f, WHITE, size)
    }

    private fun symbols() {
        var id = 860
        val cat = "Symbols"
        add(id++, cat, "Green tick", "tick check yes correct done ok right approve", art = { c, _ -> tick(c, 1f) })
        add(id++, cat, "Tick pop", "tick check pop yes correct done ok right approve animated", frames = 3, fps = 4f, art = { c, f -> tick(c, floatArrayOf(0.8f, 1f, 1.08f)[f]) })
        add(id++, cat, "Red cross", "cross x no wrong incorrect close delete reject", art = { c, _ ->
            badge(c, RED)
            c.drawLine(84f, 84f, 172f, 172f, lineP(WHITE, 24f)); c.drawLine(172f, 84f, 84f, 172f, lineP(WHITE, 24f))
        })
        add(id++, cat, "Question mark", "question mark why what ask quiz", live = 2, art = { c, _ -> glyph(c, BLUE, "?") })
        add(id++, cat, "Exclamation mark", "exclamation mark attention important alert", live = 5, art = { c, _ -> glyph(c, ORANGE, "!") })
        add(id++, cat, "Double mark", "question exclamation interrobang what surprise shocked", art = { c, _ -> glyph(c, PURPLE, "!?", 130f) })
        add(id++, cat, "Plus", "plus add more positive increase", art = { c, _ ->
            badge(c, GREEN)
            c.drawLine(128f, 74f, 128f, 182f, lineP(WHITE, 24f)); c.drawLine(74f, 128f, 182f, 128f, lineP(WHITE, 24f))
        })
        add(id++, cat, "Minus", "minus subtract less negative decrease", art = { c, _ ->
            badge(c, RED)
            c.drawLine(74f, 128f, 182f, 128f, lineP(WHITE, 24f))
        })
        add(id++, cat, "Equals", "equals same equal result sign", art = { c, _ ->
            badge(c, TEAL)
            c.drawLine(76f, 102f, 180f, 102f, lineP(WHITE, 22f)); c.drawLine(76f, 154f, 180f, 154f, lineP(WHITE, 22f))
        })
        add(id++, cat, "Multiply", "multiply times cross x maths", art = { c, _ ->
            badge(c, BLUE)
            c.drawLine(86f, 86f, 170f, 170f, lineP(WHITE, 22f)); c.drawLine(170f, 86f, 86f, 170f, lineP(WHITE, 22f))
        })
        add(id++, cat, "Divide", "divide division maths split", art = { c, _ ->
            badge(c, PURPLE)
            c.drawLine(74f, 128f, 182f, 128f, lineP(WHITE, 20f))
            c.drawCircle(128f, 84f, 13f, fillP().apply { color = WHITE }); c.drawCircle(128f, 172f, 13f, fillP().apply { color = WHITE })
        })
        add(id++, cat, "Percent", "percent percentage discount rate", art = { c, _ -> glyph(c, ORANGE, "%") })
        add(id++, cat, "Hash", "hash hashtag number sign social", art = { c, _ -> glyph(c, PINK, "#") })
        add(id++, cat, "At sign", "at sign mention email username", art = { c, _ -> glyph(c, TEAL, "@") })
        add(id++, cat, "Infinity", "infinity forever endless loop unlimited", art = { c, _ -> glyph(c, DARK, "∞") })
        add(id++, cat, "Prohibited", "prohibited no ban forbidden not allowed stop sign", art = { c, _ ->
            c.drawCircle(128f, 128f, 96f, lineP(0xFFE53935.toInt(), 24f))
            c.drawLine(60f, 60f, 196f, 196f, lineP(0xFFE53935.toInt(), 24f))
        })
        add(id++, cat, "Stop sign", "stop sign octagon halt danger traffic", live = 4, art = { c, _ ->
            val oct = Path().apply {
                for (i in 0 until 8) {
                    val a = PI / 8 + i * PI / 4
                    val x = (128 + 108 * cos(a)).toFloat(); val y = (128 + 108 * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            gloss(c, oct, RED.top, RED.bot, RED.edge, 8f)
            c.drawPath(oct, lineP(WHITE, 5f))
            bigText(c, "STOP", 128f, 128f, 170f, 70f, WHITE, RED.edge)
        })
        add(id++, cat, "Info", "info information i help details about", art = { c, _ -> glyph(c, BLUE, "i") })
        add(id++, cat, "Checkbox ticked", "checkbox ticked done checklist complete task yes", art = { c, _ ->
            gloss(c, roundRect(30f, 30f, 226f, 226f, 36f), WHITE, 0xFFE3F2FD.toInt(), BLUE.edge, 8f)
            c.drawPath(Path().apply { moveTo(70f, 132f); lineTo(112f, 174f); lineTo(188f, 84f) }, lineP(0xFF2E7D32.toInt(), 24f))
        })
        add(id++, cat, "Checkbox crossed", "checkbox crossed no wrong checklist fail task", art = { c, _ ->
            gloss(c, roundRect(30f, 30f, 226f, 226f, 36f), WHITE, 0xFFFFEBEE.toInt(), RED.edge, 8f)
            c.drawLine(78f, 78f, 178f, 178f, lineP(0xFFC62828.toInt(), 24f)); c.drawLine(178f, 78f, 78f, 178f, lineP(0xFFC62828.toInt(), 24f))
        })
        add(id++, cat, "Heart", "heart love like favourite red valentine", live = 1, art = { c, _ ->
            gloss(c, heartPath(128f, 140f, 1f), 0xFFFF6B7D.toInt(), 0xFFD01F3C.toInt(), 0xFF8B0F25.toInt(), 7f)
            shine(c, 82f, 88f, 24f, 10f, -35f)
        })
        add(id++, cat, "Broken heart", "broken heart sad breakup heartbreak crack", art = { c, _ ->
            gloss(c, heartPath(128f, 140f, 1f), 0xFFFF6B7D.toInt(), 0xFFD01F3C.toInt(), 0xFF8B0F25.toInt(), 7f)
            c.drawPath(Path().apply { moveTo(128f, 84f); lineTo(150f, 126f); lineTo(110f, 158f); lineTo(142f, 196f); lineTo(128f, 228f) }, lineP(WHITE, 10f))
        })
        add(id++, cat, "Repeat", "repeat loop refresh reload again cycle replay", live = 6, art = { c, _ ->
            c.drawArc(RectF(40f, 40f, 216f, 216f), 30f, 280f, false, lineP(0xFF42A5F5.toInt(), 22f))
            c.drawPath(poly(186f, 24f, 232f, 84f, 160f, 90f), fillP().apply { color = 0xFF42A5F5.toInt() })
        })
    }

    // ------------------------------------------------------------ hands

    private fun hand(c: Canvas, up: BooleanArray, thumb: Boolean) {
        val xs = floatArrayOf(80f, 106f, 132f, 158f)
        val tops = floatArrayOf(40f, 24f, 38f, 70f)
        if (thumb) {
            c.save(); c.rotate(-40f, 84f, 176f)
            gloss(c, roundRect(34f, 150f, 92f, 182f, 16f), YEL1, YEL2, YELE, 5f)
            c.restore()
        }
        for (i in 0 until 4) if (up[i]) gloss(c, roundRect(xs[i], tops[i], xs[i] + 24f, 150f, 12f), YEL1, YEL2, YELE, 5f)
        gloss(c, roundRect(76f, 118f, 184f, 226f, 28f), YEL1, YEL2, YELE, 6f)
        for (i in 0 until 4) if (!up[i]) gloss(c, roundRect(xs[i], 108f, xs[i] + 24f, 152f, 12f), YEL1, YEL2, YELE, 5f)
    }

    private fun thumbUp(c: Canvas) {
        gloss(c, roundRect(22f, 116f, 62f, 224f, 8f), 0xFF42A5F5.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 5f)
        gloss(c, roundRect(66f, 114f, 214f, 226f, 28f), YEL1, YEL2, YELE, 6f)
        c.save(); c.rotate(-8f, 110f, 90f)
        gloss(c, roundRect(80f, 30f, 128f, 130f, 22f), YEL1, YEL2, YELE, 6f)
        c.restore()
        for (i in 0 until 3) c.drawLine(130f, 150f + i * 26f, 200f, 150f + i * 26f, lineP(YELE, 4f))
    }

    private fun hands() {
        var id = 900
        val cat = "Hands"
        val all = booleanArrayOf(true, true, true, true)
        add(id++, cat, "Open hand", "open hand palm stop high five hello", art = { c, _ -> hand(c, all, true) })
        add(id++, cat, "Waving hand", "waving hand wave hello hi bye goodbye greeting", frames = 3, fps = 4f, art = { c, f ->
            c.save(); c.rotate(floatArrayOf(-14f, 0f, 14f)[f], 128f, 226f)
            hand(c, all, true)
            c.restore()
        })
        add(id++, cat, "Peace hand", "peace victory v sign two fingers hand", art = { c, _ -> hand(c, booleanArrayOf(true, true, false, false), false) })
        add(id++, cat, "Pointing up", "pointing up hand index finger one first attention", live = 2, art = { c, _ -> hand(c, booleanArrayOf(true, false, false, false), true) })
        add(id++, cat, "Pointing right", "pointing right hand index finger this there look", live = 3, art = { c, _ ->
            c.save(); c.rotate(90f, 128f, 128f)
            hand(c, booleanArrayOf(true, false, false, false), true)
            c.restore()
        })
        add(id++, cat, "Fist", "fist hand punch power strong solidarity", live = 5, art = { c, _ -> hand(c, booleanArrayOf(false, false, false, false), false) })
        add(id++, cat, "Rock hand", "rock hand horns metal music cool", art = { c, _ -> hand(c, booleanArrayOf(true, false, false, true), true) })
        add(id++, cat, "OK hand", "ok hand perfect fine good sign", art = { c, _ ->
            hand(c, booleanArrayOf(false, true, true, true), false)
            c.drawCircle(88f, 122f, 28f, lineP(YELE, 20f)); c.drawCircle(88f, 122f, 28f, lineP(YEL2, 11f))
        })
        add(id++, cat, "Thumbs down", "thumbs down dislike bad no disapprove", live = 2, art = { c, _ ->
            c.save(); c.scale(1f, -1f, 128f, 128f)
            thumbUp(c)
            c.restore()
        })
    }

    // ------------------------------------------------------------ objects

    private fun oval(c: Canvas, l: Float, t: Float, r: Float, b: Float, color: Int) {
        c.drawOval(RectF(l, t, r, b), fillP().apply { this.color = color })
    }

    private fun lock(c: Canvas, open: Boolean) {
        val sh = lineP(0xFF9E9E9E.toInt(), 22f)
        if (open) {
            c.drawArc(RectF(76f, 8f, 180f, 112f), 180f, 180f, false, sh)
            c.drawLine(76f, 60f, 76f, 118f, sh)
        } else {
            c.drawArc(RectF(76f, 28f, 180f, 132f), 180f, 180f, false, sh)
            c.drawLine(76f, 80f, 76f, 120f, sh); c.drawLine(180f, 80f, 180f, 120f, sh)
        }
        gloss(c, roundRect(52f, 110f, 204f, 232f, 26f), 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 7f)
        c.drawCircle(128f, 160f, 15f, fillP().apply { color = 0xFF3E2723.toInt() })
        c.drawPath(poly(120f, 164f, 136f, 164f, 140f, 198f, 116f, 198f), fillP().apply { color = 0xFF3E2723.toInt() })
    }

    private fun objects() {
        var id = 920
        val cat = "Objects"
        add(id++, cat, "Light bulb", "light bulb idea lamp think tip creative", frames = 2, fps = 3f, art = { c, f ->
            if (f == 1) for (i in 0 until 8) {
                val a = i * PI / 4
                c.drawLine((128 + 82 * cos(a)).toFloat(), (104 + 82 * sin(a)).toFloat(), (128 + 104 * cos(a)).toFloat(), (104 + 104 * sin(a)).toFloat(), lineP(0xFFFFB300.toInt(), 9f))
            }
            gloss(c, Path().apply { addCircle(128f, 104f, 62f, Path.Direction.CW) }, 0xFFFFF59D.toInt(), if (f == 1) 0xFFFFB300.toInt() else 0xFFFFE082.toInt(), 0xFFB26A00.toInt(), 6f)
            gloss(c, roundRect(100f, 156f, 156f, 190f, 8f), 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 0xFF455A64.toInt(), 5f)
            gloss(c, roundRect(106f, 190f, 150f, 218f, 10f), 0xFFB0BEC5.toInt(), 0xFF546E7A.toInt(), 0xFF37474F.toInt(), 5f)
            c.drawPath(Path().apply { moveTo(106f, 156f); lineTo(116f, 112f); lineTo(128f, 138f); lineTo(140f, 112f); lineTo(150f, 156f) }, lineP(0xFFB26A00.toInt(), 5f))
            shine(c, 100f, 78f, 14f, 8f)
        })
        add(id++, cat, "Key", "key access unlock password secret gold", art = { c, _ ->
            val ring = Path().apply { addCircle(78f, 112f, 56f, Path.Direction.CW); addCircle(78f, 112f, 22f, Path.Direction.CCW) }
            gloss(c, ring, 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 6f)
            gloss(c, roundRect(120f, 100f, 236f, 126f, 10f), 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 6f)
            gloss(c, roundRect(190f, 124f, 208f, 164f, 4f), 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 5f)
            gloss(c, roundRect(214f, 124f, 232f, 150f, 4f), 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 5f)
        })
        add(id++, cat, "Lock", "lock locked secure safe private security closed", art = { c, _ -> lock(c, false) })
        add(id++, cat, "Unlock", "unlock unlocked open access unsafe", art = { c, _ -> lock(c, true) })
        add(id++, cat, "Gift", "gift present box surprise birthday reward", live = 2, art = { c, _ ->
            gloss(c, roundRect(40f, 112f, 216f, 232f, 10f), RED.top, RED.bot, RED.edge, 6f)
            gloss(c, roundRect(28f, 84f, 228f, 124f, 8f), 0xFFFF8A80.toInt(), RED.bot, RED.edge, 6f)
            c.drawRect(112f, 84f, 144f, 232f, fillP().apply { color = 0xFFFFD54F.toInt() })
            c.drawOval(RectF(72f, 36f, 128f, 86f), lineP(0xFFFFB300.toInt(), 12f))
            c.drawOval(RectF(128f, 36f, 184f, 86f), lineP(0xFFFFB300.toInt(), 12f))
        })
        add(id++, cat, "Bell", "bell notification alert ring alarm subscribe", live = 9, art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(128f, 28f); cubicTo(70f, 28f, 64f, 100f, 56f, 160f); lineTo(40f, 188f); lineTo(216f, 188f); lineTo(200f, 160f); cubicTo(192f, 100f, 186f, 28f, 128f, 28f); close()
            }, 0xFFFFE082.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 7f)
            disc(c, 128f, 214f, 18f, 0xFFFFCA28.toInt(), 0xFFB26A00.toInt(), 0xFF8D5A00.toInt(), 5f)
            shine(c, 96f, 84f, 14f, 30f, 12f)
        })
        add(id++, cat, "Magnifier", "magnifier magnifying glass search find zoom look", live = 3, art = { c, _ ->
            c.drawLine(152f, 152f, 222f, 222f, lineP(0xFF5D4037.toInt(), 28f))
            c.drawCircle(104f, 104f, 68f, fillP().apply { color = 0x66B3E5FC })
            c.drawCircle(104f, 104f, 68f, lineP(0xFF78909C.toInt(), 16f))
            shine(c, 80f, 78f, 18f, 8f, -35f)
        })
        add(id++, cat, "Envelope", "envelope mail email message letter inbox", art = { c, _ ->
            gloss(c, roundRect(20f, 56f, 236f, 200f, 14f), WHITE, 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 6f)
            c.drawPath(Path().apply { moveTo(26f, 66f); lineTo(128f, 140f); lineTo(230f, 66f) }, lineP(0xFF607D8B.toInt(), 6f))
        })
        add(id++, cat, "Pencil", "pencil write edit draw note school", art = { c, _ ->
            c.save(); c.rotate(45f, 128f, 128f)
            gloss(c, roundRect(96f, 40f, 160f, 178f, 4f), YEL1, YEL2, YELE, 6f)
            gloss(c, roundRect(96f, 18f, 160f, 48f, 8f), 0xFFF8BBD0.toInt(), 0xFFE91E63.toInt(), 0xFF880E4F.toInt(), 5f)
            c.drawPath(poly(96f, 178f, 160f, 178f, 128f, 236f), fillP().apply { color = 0xFFFFCCBC.toInt() })
            c.drawPath(poly(116f, 210f, 140f, 210f, 128f, 236f), fillP().apply { color = 0xFF37474F.toInt() })
            c.restore()
        })
        add(id++, cat, "Push pin", "push pin pushpin pin note location attach", art = { c, _ ->
            c.save(); c.rotate(35f, 128f, 128f)
            c.drawLine(128f, 110f, 128f, 232f, lineP(0xFF9E9E9E.toInt(), 8f))
            gloss(c, roundRect(106f, 66f, 150f, 116f, 8f), 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), RED.edge, 5f)
            gloss(c, roundRect(80f, 28f, 176f, 74f, 14f), 0xFFFF8A80.toInt(), 0xFFD32F2F.toInt(), RED.edge, 6f)
            c.restore()
        })
        add(id++, cat, "Flag", "flag banner mark goal finish country", live = 3, art = { c, _ ->
            gloss(c, roundRect(48f, 18f, 64f, 238f, 6f), 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 0xFF37474F.toInt(), 4f)
            gloss(c, Path().apply {
                moveTo(64f, 34f); cubicTo(110f, 8f, 150f, 62f, 214f, 34f); lineTo(214f, 138f); cubicTo(150f, 166f, 110f, 112f, 64f, 138f); close()
            }, RED.top, RED.bot, RED.edge, 6f)
        })
        add(id++, cat, "House", "house home building property real estate", art = { c, _ ->
            gloss(c, roundRect(54f, 116f, 202f, 226f, 6f), 0xFFFFE0B2.toInt(), 0xFFFFB74D.toInt(), 0xFF8D5A00.toInt(), 6f)
            gloss(c, poly(24f, 128f, 128f, 30f, 232f, 128f), RED.top, RED.bot, RED.edge, 7f)
            gloss(c, roundRect(108f, 162f, 148f, 226f, 6f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1A14.toInt(), 4f)
            gloss(c, roundRect(68f, 138f, 98f, 168f, 4f), 0xFFE1F5FE.toInt(), 0xFF4FC3F7.toInt(), 0xFF0277BD.toInt(), 4f)
        })
        add(id++, cat, "Globe", "globe world earth planet map international global", live = 7, art = { c, _ ->
            disc(c, 128f, 128f, 104f, 0xFF4FC3F7.toInt(), 0xFF0277BD.toInt(), 0xFF01579B.toInt(), 7f)
            oval(c, 74f, 78f, 126f, 122f, 0xFF66BB6A.toInt()); oval(c, 124f, 130f, 184f, 190f, 0xFF66BB6A.toInt()); oval(c, 152f, 72f, 188f, 100f, 0xFF66BB6A.toInt())
            c.drawOval(RectF(64f, 24f, 192f, 232f), lineP(0x88FFFFFF.toInt(), 3f))
            c.drawLine(26f, 128f, 230f, 128f, lineP(0x88FFFFFF.toInt(), 3f))
            shine(c, 90f, 62f, 30f, 12f)
        })
        add(id++, cat, "Map pin", "map pin location place gps marker position", live = 2, art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(128f, 238f); cubicTo(60f, 160f, 36f, 120f, 36f, 92f); cubicTo(36f, 48f, 76f, 18f, 128f, 18f)
                cubicTo(180f, 18f, 220f, 48f, 220f, 92f); cubicTo(220f, 120f, 196f, 160f, 128f, 238f); close()
            }, RED.top, RED.bot, RED.edge, 7f)
            c.drawCircle(128f, 92f, 34f, fillP().apply { color = WHITE })
        })
        add(id++, cat, "Lightning bolt", "lightning bolt energy power electric fast storm", live = 8, art = { c, _ ->
            gloss(c, poly(150f, 14f, 56f, 140f, 114f, 140f, 92f, 242f, 200f, 102f, 138f, 102f), YEL1, YEL2, YELE, 7f)
        })
        add(id++, cat, "Moon", "moon crescent night sleep dark evening", live = 7, art = { c, _ ->
            val a = Path().apply { addCircle(116f, 128f, 100f, Path.Direction.CW) }
            val b = Path().apply { addCircle(170f, 98f, 84f, Path.Direction.CW) }
            a.op(b, Path.Op.DIFFERENCE)
            gloss(c, a, 0xFFFFF59D.toInt(), 0xFFFFCA28.toInt(), YELE, 7f)
        })
        add(id++, cat, "Sun", "sun sunny day bright summer warm light", live = 6, art = { c, _ ->
            for (i in 0 until 12) {
                val a = i * PI / 6
                c.drawLine((128 + 80 * cos(a)).toFloat(), (128 + 80 * sin(a)).toFloat(), (128 + 114 * cos(a)).toFloat(), (128 + 114 * sin(a)).toFloat(), lineP(0xFFFFB300.toInt(), 14f))
            }
            disc(c, 128f, 128f, 62f, 0xFFFFF176.toInt(), 0xFFFFB300.toInt(), YELE, 7f)
        })
        add(id++, cat, "Cloud", "cloud weather sky cloudy storage", live = 7, art = { c, _ ->
            val p = Path().apply {
                addCircle(90f, 140f, 46f, Path.Direction.CW); addCircle(140f, 110f, 56f, Path.Direction.CW); addCircle(188f, 146f, 40f, Path.Direction.CW)
                addRoundRect(RectF(60f, 150f, 210f, 196f), 24f, 24f, Path.Direction.CW)
            }
            gloss(c, p, WHITE, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 6f)
        })
        add(id++, cat, "Umbrella", "umbrella rain weather protection insurance", live = 9, art = { c, _ ->
            c.drawLine(128f, 130f, 128f, 204f, lineP(0xFF5D4037.toInt(), 12f))
            c.drawArc(RectF(100f, 184f, 128f, 224f), 0f, 180f, false, lineP(0xFF5D4037.toInt(), 12f))
            gloss(c, Path().apply {
                moveTo(20f, 130f); cubicTo(20f, 40f, 236f, 40f, 236f, 130f)
                quadTo(208f, 104f, 182f, 130f); quadTo(155f, 104f, 128f, 130f); quadTo(101f, 104f, 74f, 130f); quadTo(48f, 104f, 20f, 130f); close()
            }, RED.top, RED.bot, RED.edge, 6f)
        })
        add(id++, cat, "Water drop", "water drop droplet rain liquid tear blue", live = 7, art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(128f, 16f); cubicTo(150f, 70f, 206f, 110f, 206f, 160f); cubicTo(206f, 206f, 170f, 238f, 128f, 238f)
                cubicTo(86f, 238f, 50f, 206f, 50f, 160f); cubicTo(50f, 110f, 106f, 70f, 128f, 16f); close()
            }, 0xFF81D4FA.toInt(), 0xFF0277BD.toInt(), 0xFF01579B.toInt(), 6f)
            shine(c, 98f, 166f, 12f, 28f, 15f)
        })
        add(id++, cat, "Snowflake", "snowflake snow winter cold ice frozen", live = 6, art = { c, _ ->
            val p = lineP(0xFF4FC3F7.toInt(), 10f)
            for (i in 0 until 6) {
                val a = i * PI / 3
                c.drawLine(128f, 128f, (128 + 108 * cos(a)).toFloat(), (128 + 108 * sin(a)).toFloat(), p)
                for (s in intArrayOf(-1, 1)) {
                    val b = a + s * 0.7
                    val sx = (128 + 64 * cos(a)).toFloat(); val sy = (128 + 64 * sin(a)).toFloat()
                    c.drawLine(sx, sy, sx + (34 * cos(b)).toFloat(), sy + (34 * sin(b)).toFloat(), p)
                }
            }
        })
        add(id++, cat, "Phone", "phone smartphone mobile call app screen", art = { c, _ ->
            gloss(c, roundRect(66f, 14f, 190f, 242f, 26f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 6f)
            gloss(c, roundRect(78f, 44f, 178f, 204f, 6f), 0xFF81D4FA.toInt(), 0xFF0277BD.toInt(), 0xFF01579B.toInt(), 3f)
            c.drawCircle(128f, 224f, 8f, fillP().apply { color = 0xFF9E9E9E.toInt() })
        })
        add(id++, cat, "Gear", "gear settings cog tools options engine setup", live = 6, art = { c, _ ->
            val g = burst(128f, 128f, 108f, 86f, 8, 0f)
            g.addCircle(128f, 128f, 36f, Path.Direction.CCW)
            gloss(c, g, 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 0xFF37474F.toInt(), 6f)
        })
        add(id++, cat, "Clipboard", "clipboard checklist list tasks report plan todo", art = { c, _ ->
            gloss(c, roundRect(46f, 30f, 210f, 238f, 16f), 0xFFFFCC80.toInt(), 0xFFB5651D.toInt(), 0xFF6D3A0C.toInt(), 6f)
            gloss(c, roundRect(62f, 58f, 194f, 222f, 6f), WHITE, 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 3f)
            gloss(c, roundRect(94f, 14f, 162f, 50f, 10f), 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 0xFF455A64.toInt(), 5f)
            for (i in 0 until 3) {
                val y = 98f + i * 44f
                c.drawPath(Path().apply { moveTo(76f, y); lineTo(86f, y + 10f); lineTo(102f, y - 10f) }, lineP(0xFF2E7D32.toInt(), 6f))
                c.drawLine(114f, y, 180f, y, lineP(0xFF90A4AE.toInt(), 6f))
            }
        })
    }

    // ------------------------------------------------------------ two-way curve waves (in the Sound group)

    private fun twoWay(rot: Float, col: Int, dot: Boolean, shadow: Boolean, counts: IntArray): (Canvas, Int) -> Unit = { c, f ->
        c.save(); c.rotate(rot, 128f, 128f)
        val n = counts[f % counts.size]
        val start = if (dot) 40f else 26f
        for (side in 0..1) {
            c.save()
            if (side == 1) c.rotate(180f, 128f, 128f)
            for (k in 0 until n) {
                val r = start + k * 30f
                val rect = RectF(128f - r, 128f - r, 128f + r, 128f + r)
                if (shadow) c.drawArc(rect, -42f, 84f, false, lineP(0x66000000, 22f))
                c.drawArc(rect, -42f, 84f, false, lineP(col, 16f))
            }
            c.restore()
        }
        if (dot) {
            if (shadow) c.drawCircle(128f, 128f, 19f, fillP().apply { color = 0x66000000 })
            c.drawCircle(128f, 128f, 15f, fillP().apply { color = col })
        }
        c.restore()
    }

    private fun waves() {
        var id = 950
        val seq = intArrayOf(3, 1, 2, 3)
        val cols = listOf(
            "blue" to 0xFF1E88E5, "red" to 0xFFE53935, "green" to 0xFF00C853, "yellow" to 0xFFFFC400,
            "purple" to 0xFF8E24AA, "orange" to 0xFFFF6D00, "pink" to 0xFFFF4081, "cyan" to 0xFF00E5FF,
            "lime" to 0xFFC6FF00, "teal" to 0xFF1DE9B6, "dark" to 0xFF263238, "white" to 0xFFFFFFFF
        )
        for ((n, col) in cols) {
            val c = col.toInt()
            val sh = n == "white"
            add(id++, "Sound", "Wave both sides $n", "curve wave both sides two way left right sound signal arcs broadcast no dot $n", frames = 4, fps = 3f, art = twoWay(0f, c, false, sh, seq))
            add(id++, "Sound", "Wave both sides dot $n", "curve wave both sides two way left right sound signal arcs broadcast dot centre middle $n", frames = 4, fps = 3f, art = twoWay(0f, c, true, sh, seq))
            add(id++, "Sound", "Wave up and down $n", "curve wave up down two way vertical sound signal arcs no dot $n", frames = 4, fps = 3f, art = twoWay(90f, c, false, sh, seq))
            add(id++, "Sound", "Wave up and down dot $n", "curve wave up down two way vertical sound signal arcs dot centre middle $n", frames = 4, fps = 3f, art = twoWay(90f, c, true, sh, seq))
        }
    }
}
