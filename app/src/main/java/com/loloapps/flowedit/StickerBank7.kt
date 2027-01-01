package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerBank.roundRect
import com.loloapps.flowedit.StickerBank4.poly

/** Seventh part of the sticker bank: lamps (to place with the street-light ray effect, or on their own). */
object StickerBank7 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    init {
        lamps()
    }

    private fun withAlpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a shl 24)

    /** A soft round glow. */
    private fun halo(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, a: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy, r, intArrayOf(withAlpha(color, a), withAlpha(color, 0)), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
    }

    /** A cone of light that fades from [y0] to [y1]. */
    private fun cone(c: Canvas, path: Path, y0: Float, y1: Float, color: Int, a: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, y0, 0f, y1, withAlpha(color, a), withAlpha(color, 0), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
    }

    private val LIGHT = 0xFFFFE066.toInt()

    /** level: 0 = off, 1 = on, 2 = dim. */
    private fun streetLamp(c: Canvas, level: Int) {
        if (level > 0) {
            cone(c, poly(172f, 62f, 198f, 62f, 250f, 240f, 120f, 240f), 62f, 240f, LIGHT, if (level == 1) 170 else 90)
            halo(c, 186f, 58f, 52f, LIGHT, if (level == 1) 190 else 100)
        }
        gloss(c, roundRect(100f, 226f, 156f, 246f, 6f), 0xFF78909C.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 5f)
        gloss(c, roundRect(118f, 96f, 138f, 232f, 6f), 0xFF90A4AE.toInt(), 0xFF546E7A.toInt(), 0xFF263238.toInt(), 5f)
        c.drawPath(Path().apply { moveTo(128f, 104f); quadTo(128f, 44f, 176f, 44f) }, lineP(0xFF455A64.toInt(), 10f))
        gloss(c, poly(150f, 36f, 224f, 36f, 210f, 58f, 164f, 58f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 5f)
        val bulb = when (level) { 1 -> 0xFFFFF59D.toInt(); 2 -> 0xFFD8C46A.toInt(); else -> 0xFF9E9E8A.toInt() }
        c.drawOval(RectF(168f, 54f, 204f, 70f), fillP().apply { color = bulb })
        if (level == 1) c.drawOval(RectF(178f, 56f, 194f, 64f), fillP().apply { color = 0xFFFFFFFF.toInt() })
    }

    private fun hangingBulb(c: Canvas, on: Boolean) {
        if (on) halo(c, 128f, 156f, 120f, LIGHT, 170)
        c.drawLine(128f, 0f, 128f, 96f, lineP(0xFF263238.toInt(), 6f))
        gloss(c, roundRect(108f, 90f, 148f, 124f, 7f), 0xFF90A4AE.toInt(), 0xFF546E7A.toInt(), 0xFF263238.toInt(), 5f)
        val top = if (on) 0xFFFFF9C4.toInt() else 0xFFE0E0D0.toInt()
        val mid = if (on) 0xFFFFD54F.toInt() else 0xFFB0B09A.toInt()
        gloss(c, Path().apply { addCircle(128f, 158f, 38f, Path.Direction.CW) }, top, mid, 0xFF8D6E00.toInt(), 5f)
        if (on) shine(c, 114f, 142f, 12f, 8f)
    }

    private fun deskLamp(c: Canvas, on: Boolean) {
        if (on) {
            cone(c, poly(112f, 102f, 170f, 126f, 240f, 242f, 120f, 242f), 102f, 242f, LIGHT, 150)
            halo(c, 140f, 114f, 50f, LIGHT, 170)
        }
        gloss(c, roundRect(70f, 226f, 170f, 244f, 8f), 0xFF78909C.toInt(), 0xFF455A64.toInt(), 0xFF263238.toInt(), 5f)
        c.drawLine(120f, 228f, 92f, 150f, lineP(0xFF455A64.toInt(), 10f))
        c.drawLine(92f, 150f, 134f, 88f, lineP(0xFF455A64.toInt(), 10f))
        c.drawCircle(92f, 150f, 8f, fillP().apply { color = 0xFF263238.toInt() })
        gloss(c, poly(112f, 72f, 178f, 94f, 160f, 126f, 100f, 104f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 5f)
        c.drawOval(RectF(120f, 106f, 160f, 124f), fillP().apply { color = if (on) 0xFFFFF59D.toInt() else 0xFF9E9E8A.toInt() })
    }

    private fun lamps() {
        var id = 1500
        val cat = "Objects"
        val k = "lamp light street lamp streetlight lamppost night road lighting"
        add(id++, cat, "Street lamp", k, art = { c, _ -> streetLamp(c, 1) })
        add(id++, cat, "Street lamp, blinking", "$k blink blinking on off", frames = 2, fps = 2.5f, art = { c, f -> streetLamp(c, if (f == 0) 1 else 0) })
        add(id++, cat, "Street lamp, flickering", "$k flicker flickering faulty horror broken", frames = 8, fps = 9f, art = { c, f ->
            streetLamp(c, intArrayOf(1, 1, 0, 1, 0, 2, 1, 0)[f % 8])
        })
        add(id++, cat, "Street lamp, off", "$k off dark switched off", art = { c, _ -> streetLamp(c, 0) })
        add(id++, cat, "Hanging bulb", "hanging bulb light lamp ceiling room interrogation", art = { c, _ -> hangingBulb(c, true) })
        add(id++, cat, "Hanging bulb, blinking", "hanging bulb light lamp ceiling blink blinking flicker", frames = 2, fps = 3f, art = { c, f -> hangingBulb(c, f == 0) })
        add(id++, cat, "Desk lamp", "desk lamp study table lamp light reading", art = { c, _ -> deskLamp(c, true) })
        add(id++, cat, "Desk lamp, blinking", "desk lamp study table lamp light blink blinking", frames = 2, fps = 2.5f, art = { c, f -> deskLamp(c, f == 0) })
    }
}
