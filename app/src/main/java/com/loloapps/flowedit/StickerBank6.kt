package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerBank.roundRect
import com.loloapps.flowedit.StickerBank4.disc
import com.loloapps.flowedit.StickerBank4.poly
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Sixth part of the sticker bank: animals, food and transport. */
object StickerBank6 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    private val WHITE = Color.WHITE
    private val INK = 0xFF2B1A14.toInt()

    init {
        animals()
        food()
        transport()
    }

    // ------------------------------------------------------------ small tools

    private fun ovalPath(cx: Float, cy: Float, rx: Float, ry: Float) = Path().apply { addOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), Path.Direction.CW) }

    private fun ov(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, top: Int, bot: Int, edge: Int, w: Float = 6f) =
        gloss(c, ovalPath(cx, cy, rx, ry), top, bot, edge, w)

    private fun flat(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int) {
        c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), fillP().apply { this.color = color })
    }

    private fun dot(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) = c.drawCircle(cx, cy, r, fillP().apply { this.color = color })

    private fun eye(c: Canvas, cx: Float, cy: Float, r: Float = 12f) {
        dot(c, cx, cy, r, INK)
        dot(c, cx - r * 0.3f, cy - r * 0.35f, r * 0.34f, WHITE)
    }

    private fun smileArc(c: Canvas, cx: Float, cy: Float, w: Float, h: Float, sw: Float = 6f) {
        c.drawArc(RectF(cx - w, cy - h, cx + w, cy + h), 20f, 140f, false, lineP(INK, sw))
    }

    private fun whiskers(c: Canvas, y: Float, col: Int = INK) {
        val p = lineP(col, 4f)
        c.drawLine(70f, y, 16f, y - 12f, p); c.drawLine(70f, y + 12f, 14f, y + 16f, p)
        c.drawLine(186f, y, 240f, y - 12f, p); c.drawLine(186f, y + 12f, 242f, y + 16f, p)
    }

    // ------------------------------------------------------------ animals

    private fun animals() {
        val cat = "Animals"
        var id = 1000
        add(id++, cat, "Cat", "cat kitten pet animal meow cute", live = 3, art = { c, _ ->
            gloss(c, poly(34f, 128f, 44f, 22f, 112f, 62f), 0xFFFFB74D.toInt(), 0xFFF57C00.toInt(), 0xFF8A3B00.toInt(), 6f)
            gloss(c, poly(222f, 128f, 212f, 22f, 144f, 62f), 0xFFFFB74D.toInt(), 0xFFF57C00.toInt(), 0xFF8A3B00.toInt(), 6f)
            c.drawPath(poly(52f, 100f, 56f, 50f, 94f, 72f), fillP().apply { color = 0xFFFF8A80.toInt() })
            c.drawPath(poly(204f, 100f, 200f, 50f, 162f, 72f), fillP().apply { color = 0xFFFF8A80.toInt() })
            ov(c, 128f, 148f, 102f, 88f, 0xFFFFCC80.toInt(), 0xFFFB8C00.toInt(), 0xFF8A3B00.toInt(), 6f)
            eye(c, 90f, 136f); eye(c, 166f, 136f)
            c.drawPath(poly(116f, 160f, 140f, 160f, 128f, 174f), fillP().apply { color = 0xFFEC407A.toInt() })
            smileArc(c, 114f, 176f, 14f, 10f); smileArc(c, 142f, 176f, 14f, 10f)
            whiskers(c, 168f)
        })
        add(id++, cat, "Dog", "dog puppy pet animal bark cute", live = 3, art = { c, _ ->
            c.save(); c.rotate(14f, 40f, 110f); ov(c, 40f, 110f, 30f, 62f, 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1A14.toInt(), 6f); c.restore()
            c.save(); c.rotate(-14f, 216f, 110f); ov(c, 216f, 110f, 30f, 62f, 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1A14.toInt(), 6f); c.restore()
            ov(c, 128f, 128f, 88f, 98f, 0xFFFFE0B2.toInt(), 0xFFFFB74D.toInt(), 0xFF8A5A00.toInt(), 6f)
            ov(c, 128f, 170f, 52f, 44f, WHITE, 0xFFFFE0B2.toInt(), 0xFF8A5A00.toInt(), 4f)
            eye(c, 94f, 108f); eye(c, 162f, 108f)
            flat(c, 128f, 150f, 22f, 15f, INK)
            c.drawLine(128f, 160f, 128f, 180f, lineP(INK, 5f))
            smileArc(c, 112f, 178f, 16f, 12f, 5f); smileArc(c, 144f, 178f, 16f, 12f, 5f)
            ov(c, 128f, 204f, 16f, 18f, 0xFFFF8A80.toInt(), 0xFFE53935.toInt(), 0xFF8E1B1B.toInt(), 3f)
        })
        add(id++, cat, "Panda", "panda bear china cute animal", live = 3, art = { c, _ ->
            disc(c, 52f, 50f, 34f, 0xFF455A64.toInt(), INK, INK, 4f); disc(c, 204f, 50f, 34f, 0xFF455A64.toInt(), INK, INK, 4f)
            ov(c, 128f, 134f, 106f, 94f, WHITE, 0xFFE0E0E0.toInt(), 0xFF424242.toInt(), 6f)
            c.save(); c.rotate(-24f, 84f, 120f); flat(c, 84f, 120f, 26f, 36f, INK); c.restore()
            c.save(); c.rotate(24f, 172f, 120f); flat(c, 172f, 120f, 26f, 36f, INK); c.restore()
            dot(c, 88f, 118f, 10f, WHITE); dot(c, 168f, 118f, 10f, WHITE); dot(c, 90f, 120f, 5f, INK); dot(c, 166f, 120f, 5f, INK)
            flat(c, 128f, 160f, 18f, 12f, INK)
            smileArc(c, 114f, 172f, 14f, 10f, 5f); smileArc(c, 142f, 172f, 14f, 10f, 5f)
        })
        add(id++, cat, "Fox", "fox wild animal clever orange", live = 3, art = { c, _ ->
            gloss(c, poly(30f, 130f, 36f, 18f, 108f, 70f), 0xFFFF9800.toInt(), 0xFFE65100.toInt(), 0xFF7A2E00.toInt(), 6f)
            gloss(c, poly(226f, 130f, 220f, 18f, 148f, 70f), 0xFFFF9800.toInt(), 0xFFE65100.toInt(), 0xFF7A2E00.toInt(), 6f)
            ov(c, 128f, 144f, 104f, 86f, 0xFFFF9800.toInt(), 0xFFE65100.toInt(), 0xFF7A2E00.toInt(), 6f)
            c.drawPath(Path().apply { moveTo(28f, 150f); quadTo(128f, 112f, 228f, 150f); quadTo(196f, 228f, 128f, 234f); quadTo(60f, 228f, 28f, 150f); close() }, fillP().apply { color = WHITE })
            eye(c, 92f, 126f); eye(c, 164f, 126f)
            flat(c, 128f, 196f, 14f, 10f, INK)
            smileArc(c, 116f, 206f, 12f, 8f, 4f); smileArc(c, 140f, 206f, 12f, 8f, 4f)
        })
        add(id++, cat, "Bear", "bear brown animal teddy cute forest", live = 3, art = { c, _ ->
            disc(c, 48f, 52f, 32f, 0xFF8D6E63.toInt(), 0xFF5D4037.toInt(), 0xFF3E2723.toInt(), 5f); disc(c, 208f, 52f, 32f, 0xFF8D6E63.toInt(), 0xFF5D4037.toInt(), 0xFF3E2723.toInt(), 5f)
            ov(c, 128f, 134f, 104f, 94f, 0xFFA1887F.toInt(), 0xFF6D4C41.toInt(), 0xFF3E2723.toInt(), 6f)
            ov(c, 128f, 168f, 46f, 38f, 0xFFFFE0B2.toInt(), 0xFFD7A86E.toInt(), 0xFF3E2723.toInt(), 4f)
            eye(c, 90f, 116f); eye(c, 166f, 116f)
            flat(c, 128f, 152f, 18f, 12f, INK)
            smileArc(c, 116f, 166f, 12f, 9f, 5f); smileArc(c, 140f, 166f, 12f, 9f, 5f)
        })
        add(id++, cat, "Rabbit", "rabbit bunny easter animal cute ears", live = 2, art = { c, _ ->
            ov(c, 88f, 58f, 24f, 64f, WHITE, 0xFFEEEEEE.toInt(), 0xFF757575.toInt(), 5f); flat(c, 88f, 62f, 11f, 44f, 0xFFF8BBD0.toInt())
            ov(c, 168f, 58f, 24f, 64f, WHITE, 0xFFEEEEEE.toInt(), 0xFF757575.toInt(), 5f); flat(c, 168f, 62f, 11f, 44f, 0xFFF8BBD0.toInt())
            ov(c, 128f, 160f, 92f, 78f, WHITE, 0xFFE8E8E8.toInt(), 0xFF757575.toInt(), 6f)
            eye(c, 94f, 148f); eye(c, 162f, 148f)
            c.drawPath(poly(118f, 168f, 138f, 168f, 128f, 180f), fillP().apply { color = 0xFFF06292.toInt() })
            smileArc(c, 116f, 184f, 12f, 9f, 4f); smileArc(c, 140f, 184f, 12f, 9f, 4f)
            gloss(c, roundRect(118f, 190f, 128f, 210f, 3f), WHITE, 0xFFEEEEEE.toInt(), 0xFF757575.toInt(), 3f)
            gloss(c, roundRect(130f, 190f, 140f, 210f, 3f), WHITE, 0xFFEEEEEE.toInt(), 0xFF757575.toInt(), 3f)
        })
        add(id++, cat, "Frog", "frog toad green animal pond jump", live = 2, art = { c, _ ->
            ov(c, 128f, 150f, 112f, 78f, 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt(), 6f)
            disc(c, 78f, 84f, 40f, 0xFF81C784.toInt(), 0xFF43A047.toInt(), 0xFF1B4D20.toInt(), 6f)
            disc(c, 178f, 84f, 40f, 0xFF81C784.toInt(), 0xFF43A047.toInt(), 0xFF1B4D20.toInt(), 6f)
            dot(c, 78f, 86f, 24f, WHITE); dot(c, 178f, 86f, 24f, WHITE); dot(c, 82f, 88f, 12f, INK); dot(c, 174f, 88f, 12f, INK)
            c.drawArc(RectF(52f, 120f, 204f, 214f), 15f, 150f, false, lineP(0xFF1B4D20.toInt(), 7f))
            dot(c, 112f, 138f, 4f, 0xFF1B4D20.toInt()); dot(c, 144f, 138f, 4f, 0xFF1B4D20.toInt())
            flat(c, 62f, 176f, 14f, 8f, 0x66F06292)
            flat(c, 194f, 176f, 14f, 8f, 0x66F06292)
        })
        add(id++, cat, "Pig", "pig piglet farm animal pink oink", live = 3, art = { c, _ ->
            gloss(c, poly(48f, 100f, 56f, 28f, 112f, 62f), 0xFFF8BBD0.toInt(), 0xFFF06292.toInt(), 0xFF8E2352.toInt(), 5f)
            gloss(c, poly(208f, 100f, 200f, 28f, 144f, 62f), 0xFFF8BBD0.toInt(), 0xFFF06292.toInt(), 0xFF8E2352.toInt(), 5f)
            ov(c, 128f, 138f, 102f, 92f, 0xFFF8BBD0.toInt(), 0xFFF48FB1.toInt(), 0xFF8E2352.toInt(), 6f)
            eye(c, 88f, 118f); eye(c, 168f, 118f)
            ov(c, 128f, 164f, 40f, 30f, 0xFFF48FB1.toInt(), 0xFFEC407A.toInt(), 0xFF8E2352.toInt(), 5f)
            flat(c, 114f, 164f, 7f, 11f, 0xFF8E2352.toInt()); flat(c, 142f, 164f, 7f, 11f, 0xFF8E2352.toInt())
        })
        add(id++, cat, "Lion", "lion king animal jungle mane big cat", live = 3, art = { c, _ ->
            for (i in 0 until 14) {
                val a = i * 2 * PI / 14
                disc(c, (128 + 82 * cos(a)).toFloat(), (128 + 82 * sin(a)).toFloat(), 38f, 0xFFD2691E.toInt(), 0xFF8B4513.toInt(), 0xFF4E2A0B.toInt(), 4f)
            }
            disc(c, 128f, 128f, 82f, 0xFFA0522D.toInt(), 0xFF7A3B12.toInt(), 0xFF4E2A0B.toInt(), 4f)
            disc(c, 54f, 62f, 20f, 0xFFFFCC80.toInt(), 0xFFFFA726.toInt(), 0xFF8A3B00.toInt(), 4f); disc(c, 202f, 62f, 20f, 0xFFFFCC80.toInt(), 0xFFFFA726.toInt(), 0xFF8A3B00.toInt(), 4f)
            ov(c, 128f, 136f, 66f, 66f, 0xFFFFE0B2.toInt(), 0xFFFFB74D.toInt(), 0xFF8A3B00.toInt(), 5f)
            eye(c, 102f, 118f, 10f); eye(c, 154f, 118f, 10f)
            c.drawPath(poly(116f, 142f, 140f, 142f, 128f, 156f), fillP().apply { color = 0xFF6D4C41.toInt() })
            smileArc(c, 116f, 160f, 13f, 10f, 4f); smileArc(c, 140f, 160f, 13f, 10f, 4f)
        })
        add(id++, cat, "Owl", "owl bird night wise animal study", live = 7, art = { c, _ ->
            gloss(c, poly(54f, 70f, 40f, 16f, 96f, 44f), 0xFF8D6E63.toInt(), 0xFF5D4037.toInt(), 0xFF3E2723.toInt(), 5f)
            gloss(c, poly(202f, 70f, 216f, 16f, 160f, 44f), 0xFF8D6E63.toInt(), 0xFF5D4037.toInt(), 0xFF3E2723.toInt(), 5f)
            ov(c, 128f, 140f, 96f, 104f, 0xFFA1887F.toInt(), 0xFF6D4C41.toInt(), 0xFF3E2723.toInt(), 6f)
            ov(c, 128f, 180f, 56f, 52f, 0xFFFFE0B2.toInt(), 0xFFD7A86E.toInt(), 0xFF8D5A2B.toInt(), 3f)
            disc(c, 90f, 108f, 36f, WHITE, 0xFFFFF59D.toInt(), 0xFFFFA000.toInt(), 5f); disc(c, 166f, 108f, 36f, WHITE, 0xFFFFF59D.toInt(), 0xFFFFA000.toInt(), 5f)
            dot(c, 90f, 110f, 17f, INK); dot(c, 166f, 110f, 17f, INK); dot(c, 85f, 104f, 6f, WHITE); dot(c, 161f, 104f, 6f, WHITE)
            gloss(c, poly(112f, 134f, 144f, 134f, 128f, 162f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f)
        })
        add(id++, cat, "Penguin", "penguin bird antarctic cold animal ice", live = 3, art = { c, _ ->
            ov(c, 128f, 132f, 84f, 108f, 0xFF455A64.toInt(), INK, 0xFF000000.toInt(), 6f)
            ov(c, 128f, 156f, 54f, 76f, WHITE, 0xFFE0E0E0.toInt(), 0xFF9E9E9E.toInt(), 3f)
            gloss(c, poly(116f, 108f, 140f, 108f, 128f, 128f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f)
            eye(c, 100f, 90f, 10f); eye(c, 156f, 90f, 10f)
            gloss(c, ovalPath(40f, 150f, 18f, 52f), 0xFF455A64.toInt(), INK, 0xFF000000.toInt(), 4f); gloss(c, ovalPath(216f, 150f, 18f, 52f), 0xFF455A64.toInt(), INK, 0xFF000000.toInt(), 4f)
            gloss(c, ovalPath(96f, 238f, 30f, 12f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f); gloss(c, ovalPath(160f, 238f, 30f, 12f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f)
        })
        add(id++, cat, "Chick", "chick baby bird chicken farm cute yellow", live = 2, art = { c, _ ->
            ov(c, 128f, 140f, 96f, 92f, 0xFFFFF176.toInt(), 0xFFFFC107.toInt(), 0xFFB26A00.toInt(), 6f)
            for (k in 0 until 3) c.drawLine(128f + (k - 1) * 14f, 50f, 128f + (k - 1) * 22f, 26f, lineP(0xFFFFC107.toInt(), 8f))
            eye(c, 92f, 122f); eye(c, 164f, 122f)
            gloss(c, poly(112f, 144f, 144f, 144f, 128f, 166f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f)
            flat(c, 62f, 150f, 14f, 8f, 0x66F06292); flat(c, 194f, 150f, 14f, 8f, 0x66F06292)
            gloss(c, ovalPath(40f, 156f, 20f, 36f), 0xFFFFF176.toInt(), 0xFFFFB300.toInt(), 0xFFB26A00.toInt(), 4f); gloss(c, ovalPath(216f, 156f, 20f, 36f), 0xFFFFF176.toInt(), 0xFFFFB300.toInt(), 0xFFB26A00.toInt(), 4f)
        })
        add(id++, cat, "Fish", "fish sea ocean swim animal water", live = 3, art = { c, _ ->
            gloss(c, poly(176f, 128f, 240f, 66f, 240f, 190f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 5f)
            gloss(c, poly(90f, 66f, 140f, 20f, 150f, 72f), 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt(), 4f)
            ov(c, 112f, 128f, 100f, 62f, 0xFFFFCC80.toInt(), 0xFFFB8C00.toInt(), 0xFF8A3B00.toInt(), 6f)
            for (k in 0 until 3) c.drawArc(RectF(110f + k * 20f, 78f, 170f + k * 20f, 178f), -60f, 120f, false, lineP(WHITE, 8f))
            eye(c, 62f, 112f, 11f)
            c.drawArc(RectF(34f, 130f, 74f, 160f), 20f, 130f, false, lineP(0xFF8A3B00.toInt(), 4f))
        })
        add(id++, cat, "Butterfly", "butterfly insect spring wings flower nature", live = 7, frames = 2, fps = 4f, art = { c, f ->
            val k = if (f % 2 == 0) 1f else 0.72f
            c.save(); c.scale(k, 1f, 128f, 128f)
            gloss(c, ovalPath(68f, 84f, 56f, 62f), 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt(), 5f)
            gloss(c, ovalPath(188f, 84f, 56f, 62f), 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt(), 5f)
            gloss(c, ovalPath(82f, 172f, 40f, 46f), 0xFFF48FB1.toInt(), 0xFFC2185B.toInt(), 0xFF7B0F3B.toInt(), 5f)
            gloss(c, ovalPath(174f, 172f, 40f, 46f), 0xFFF48FB1.toInt(), 0xFFC2185B.toInt(), 0xFF7B0F3B.toInt(), 5f)
            dot(c, 66f, 82f, 14f, 0xFFFFF59D.toInt()); dot(c, 190f, 82f, 14f, 0xFFFFF59D.toInt())
            c.restore()
            ov(c, 128f, 128f, 12f, 76f, 0xFF5D4037.toInt(), INK, INK, 3f)
            c.drawLine(124f, 56f, 100f, 22f, lineP(INK, 4f)); c.drawLine(132f, 56f, 156f, 22f, lineP(INK, 4f))
        })
        add(id++, cat, "Bee", "bee honey insect buzz yellow nature flower", live = 7, art = { c, _ ->
            c.save(); c.rotate(-20f, 100f, 90f); flat(c, 100f, 80f, 34f, 56f, 0xAAE1F5FE.toInt()); c.drawOval(RectF(66f, 24f, 134f, 136f), lineP(0xFF90A4AE.toInt(), 3f)); c.restore()
            c.save(); c.rotate(20f, 156f, 90f); flat(c, 156f, 80f, 34f, 56f, 0xAAE1F5FE.toInt()); c.drawOval(RectF(122f, 24f, 190f, 136f), lineP(0xFF90A4AE.toInt(), 3f)); c.restore()
            ov(c, 128f, 150f, 86f, 70f, 0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFF5D3B00.toInt(), 6f)
            c.save(); c.clipPath(ovalPath(128f, 150f, 86f, 70f))
            for (k in 0 until 2) c.drawRect(88f + k * 52f, 70f, 112f + k * 52f, 230f, fillP().apply { color = INK })
            c.restore()
            c.drawPath(poly(212f, 150f, 246f, 150f, 212f, 164f), fillP().apply { color = INK })
            eye(c, 70f, 140f, 10f)
            c.drawLine(56f, 112f, 36f, 84f, lineP(INK, 4f)); c.drawLine(78f, 108f, 74f, 78f, lineP(INK, 4f))
        })

        // ------------------------------------------------------------ food
        val fd = "Food"
        add(id++, fd, "Apple", "apple fruit red healthy food snack", live = 2, art = { c, _ ->
            val p = Path().apply { addCircle(92f, 148f, 70f, Path.Direction.CW); addCircle(164f, 148f, 70f, Path.Direction.CW); addRoundRect(RectF(50f, 110f, 206f, 220f), 40f, 40f, Path.Direction.CW) }
            gloss(c, p, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 6f)
            c.drawLine(128f, 84f, 134f, 48f, lineP(0xFF5D4037.toInt(), 9f))
            gloss(c, Path().apply { moveTo(136f, 66f); quadTo(180f, 20f, 214f, 40f); quadTo(190f, 84f, 136f, 66f); close() }, 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt(), 4f)
            shine(c, 78f, 138f, 12f, 28f, 15f)
        })
        add(id++, fd, "Banana", "banana fruit yellow food snack monkey", live = 3, art = { c, _ ->
            gloss(c, Path().apply {
                moveTo(60f, 70f); cubicTo(40f, 150f, 100f, 236f, 214f, 196f); cubicTo(226f, 190f, 222f, 172f, 210f, 174f)
                cubicTo(120f, 196f, 92f, 140f, 96f, 76f); close()
            }, 0xFFFFF176.toInt(), 0xFFFFB300.toInt(), 0xFF8A5A00.toInt(), 6f)
            gloss(c, roundRect(52f, 40f, 98f, 84f, 8f), 0xFF8D6E63.toInt(), 0xFF5D4037.toInt(), 0xFF3E2723.toInt(), 4f)
        })
        add(id++, fd, "Pizza", "pizza slice cheese food italian fast", live = 2, art = { c, _ ->
            gloss(c, poly(128f, 238f, 20f, 60f, 236f, 60f), 0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFF8A5A00.toInt(), 6f)
            gloss(c, roundRect(14f, 34f, 242f, 70f, 18f), 0xFFE6B36A.toInt(), 0xFFB87333.toInt(), 0xFF6D4020.toInt(), 6f)
            disc(c, 100f, 110f, 18f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 3f)
            disc(c, 158f, 104f, 18f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 3f)
            disc(c, 128f, 156f, 16f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 3f)
        })
        add(id++, fd, "Burger", "burger hamburger cheeseburger food fast lunch", live = 2, art = { c, _ ->
            gloss(c, Path().apply { moveTo(26f, 118f); cubicTo(26f, 28f, 230f, 28f, 230f, 118f); close() }, 0xFFFFB74D.toInt(), 0xFFE08A1E.toInt(), 0xFF8A4B00.toInt(), 6f)
            for (p in listOf(80f to 66f, 128f to 52f, 176f to 66f, 104f to 90f, 154f to 90f)) flat(c, p.first, p.second, 9f, 5f, 0xFFFFF8E1.toInt())
            gloss(c, Path().apply { moveTo(20f, 128f); quadTo(46f, 156f, 72f, 128f); quadTo(100f, 156f, 128f, 128f); quadTo(156f, 156f, 184f, 128f); quadTo(210f, 156f, 236f, 128f); lineTo(236f, 122f); lineTo(20f, 122f); close() }, 0xFF9CCC65.toInt(), 0xFF43A047.toInt(), 0xFF1B4D20.toInt(), 4f)
            gloss(c, poly(26f, 140f, 230f, 140f, 214f, 166f, 128f, 184f, 42f, 166f), 0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFF8A5A00.toInt(), 4f)
            gloss(c, roundRect(24f, 164f, 232f, 198f, 16f), 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1A14.toInt(), 5f)
            gloss(c, roundRect(30f, 198f, 226f, 232f, 16f), 0xFFFFB74D.toInt(), 0xFFE08A1E.toInt(), 0xFF8A4B00.toInt(), 6f)
        })
        add(id++, fd, "Cake slice", "cake slice dessert birthday sweet food", live = 2, art = { c, _ ->
            gloss(c, roundRect(30f, 108f, 226f, 218f, 14f), 0xFFFFE0B2.toInt(), 0xFFD7A86E.toInt(), 0xFF8D5A2B.toInt(), 6f)
            c.drawRect(36f, 150f, 220f, 166f, fillP().apply { color = 0xFFF8BBD0.toInt() })
            gloss(c, Path().apply { moveTo(24f, 112f); quadTo(40f, 74f, 80f, 92f); quadTo(128f, 60f, 176f, 92f); quadTo(220f, 74f, 232f, 112f); quadTo(210f, 134f, 190f, 114f); quadTo(166f, 140f, 140f, 116f); quadTo(112f, 140f, 86f, 116f); quadTo(60f, 136f, 44f, 118f); close() }, WHITE, 0xFFF8BBD0.toInt(), 0xFFC2185B.toInt(), 5f)
            disc(c, 128f, 78f, 18f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 4f)
            c.drawArc(RectF(128f, 24f, 178f, 82f), 180f, 100f, false, lineP(0xFF2E7D32.toInt(), 5f))
        })
        add(id++, fd, "Ice cream", "ice cream cone dessert sweet summer cold food", live = 2, art = { c, _ ->
            gloss(c, poly(68f, 120f, 188f, 120f, 128f, 240f), 0xFFFFCC80.toInt(), 0xFFD08A3C.toInt(), 0xFF8D5A2B.toInt(), 6f)
            c.drawLine(88f, 142f, 150f, 204f, lineP(0xFF8D5A2B.toInt(), 4f)); c.drawLine(168f, 142f, 106f, 204f, lineP(0xFF8D5A2B.toInt(), 4f))
            disc(c, 128f, 100f, 62f, 0xFFF48FB1.toInt(), 0xFFEC407A.toInt(), 0xFF8E2352.toInt(), 6f)
            disc(c, 128f, 54f, 44f, 0xFFFFF8E1.toInt(), 0xFFFFE0B2.toInt(), 0xFF8D5A2B.toInt(), 5f)
            disc(c, 128f, 14f, 14f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 3f)
        })
        add(id++, fd, "Donut", "donut doughnut sweet dessert breakfast food", live = 6, art = { c, _ ->
            val ring = Path().apply { addCircle(128f, 128f, 108f, Path.Direction.CW) }
            val hole = Path().apply { addCircle(128f, 128f, 36f, Path.Direction.CW) }
            ring.op(hole, Path.Op.DIFFERENCE)
            gloss(c, ring, 0xFFE6B36A.toInt(), 0xFFB87333.toInt(), 0xFF6D4020.toInt(), 6f)
            val ic = Path().apply { addCircle(128f, 124f, 92f, Path.Direction.CW) }
            ic.op(Path().apply { addCircle(128f, 124f, 40f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
            gloss(c, ic, 0xFFF8BBD0.toInt(), 0xFFEC407A.toInt(), 0xFF8E2352.toInt(), 4f)
            val cols = intArrayOf(0xFFFFEB3B.toInt(), 0xFF4FC3F7.toInt(), WHITE, 0xFF9CCC65.toInt())
            for (k in 0 until 12) {
                val a = k * PI / 6 + 0.3
                val r = if (k % 2 == 0) 66f else 80f
                c.save(); c.rotate((k * 47).toFloat(), (128 + r * cos(a)).toFloat(), (124 + r * sin(a)).toFloat())
                c.drawLine((128 + r * cos(a)).toFloat() - 7f, (124 + r * sin(a)).toFloat(), (128 + r * cos(a)).toFloat() + 7f, (124 + r * sin(a)).toFloat(), lineP(cols[k % 4], 6f)); c.restore()
            }
        })
        add(id++, fd, "Coffee", "coffee cup tea hot drink cafe morning mug", live = 7, art = { c, _ ->
            for (k in 0 until 3) { val x = 90f + k * 38f; c.drawPath(Path().apply { moveTo(x, 90f); cubicTo(x - 18f, 66f, x + 18f, 46f, x, 20f) }, lineP(0xAAB0BEC5.toInt(), 8f).apply { style = android.graphics.Paint.Style.STROKE }) }
            c.drawArc(RectF(172f, 112f, 236f, 180f), -90f, 180f, false, lineP(0xFF5D4037.toInt(), 14f))
            gloss(c, Path().apply { moveTo(40f, 104f); lineTo(190f, 104f); lineTo(176f, 190f); quadTo(170f, 218f, 120f, 218f); quadTo(60f, 218f, 54f, 190f); close() }, WHITE, 0xFFE0E0E0.toInt(), 0xFF757575.toInt(), 6f)
            flat(c, 115f, 108f, 70f, 10f, 0xFF6D4C41.toInt())
            gloss(c, ovalPath(115f, 230f, 96f, 14f), 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF757575.toInt(), 5f)
        })
        add(id++, fd, "Cookie", "cookie biscuit chocolate chip dessert snack food", live = 6, art = { c, _ ->
            disc(c, 128f, 128f, 104f, 0xFFE6B36A.toInt(), 0xFFB87333.toInt(), 0xFF6D4020.toInt(), 6f)
            for (p in listOf(86f to 90f, 150f to 78f, 176f to 134f, 110f to 148f, 74f to 164f, 142f to 194f, 190f to 190f, 120f to 112f)) {
                c.save(); c.rotate(p.first, p.first, p.second)
                gloss(c, roundRect(p.first - 12f, p.second - 9f, p.first + 12f, p.second + 9f, 5f), 0xFF6D4C41.toInt(), 0xFF3E2723.toInt(), 0xFF1B0F0A.toInt(), 2f); c.restore()
            }
        })
        add(id++, fd, "Strawberry", "strawberry fruit red berry sweet food", live = 2, art = { c, _ ->
            gloss(c, Path().apply { moveTo(128f, 238f); cubicTo(40f, 190f, 22f, 110f, 54f, 84f); cubicTo(86f, 62f, 112f, 84f, 128f, 78f); cubicTo(144f, 84f, 170f, 62f, 202f, 84f); cubicTo(234f, 110f, 216f, 190f, 128f, 238f); close() },
                0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 6f)
            for (p in listOf(84f to 116f, 128f to 108f, 172f to 116f, 100f to 154f, 156f to 154f, 128f to 190f, 76f to 160f, 180f to 160f, 128f to 148f)) flat(c, p.first, p.second, 5f, 8f, 0xFFFFF59D.toInt())
            gloss(c, Path().apply { moveTo(128f, 80f); lineTo(88f, 40f); lineTo(112f, 62f); lineTo(128f, 20f); lineTo(144f, 62f); lineTo(168f, 40f); close() }, 0xFF81C784.toInt(), 0xFF2E7D32.toInt(), 0xFF1B4D20.toInt(), 4f)
        })
        add(id++, fd, "Watermelon", "watermelon slice fruit summer red green food", live = 3, art = { c, _ ->
            gloss(c, Path().apply { moveTo(16f, 82f); arcTo(RectF(16f, -56f, 240f, 220f), 180f, -180f); close() }, 0xFF66BB6A.toInt(), 0xFF1B5E20.toInt(), 0xFF0F3A14.toInt(), 6f)
            c.drawPath(Path().apply { moveTo(30f, 82f); arcTo(RectF(30f, -42f, 226f, 206f), 180f, -180f); close() }, fillP().apply { color = 0xFFE8F5E9.toInt() })
            c.drawPath(Path().apply { moveTo(44f, 82f); arcTo(RectF(44f, -28f, 212f, 192f), 180f, -180f); close() }, fillP().apply { color = 0xFFEF5350.toInt() })
            for (p in listOf(100f to 126f, 150f to 126f, 128f to 160f, 76f to 144f, 178f to 144f)) c.drawOval(RectF(p.first - 5f, p.second - 8f, p.first + 5f, p.second + 8f), fillP().apply { color = INK })
        })
        add(id++, fd, "Cupcake", "cupcake muffin dessert sweet birthday food", live = 2, art = { c, _ ->
            gloss(c, poly(52f, 124f, 204f, 124f, 184f, 232f, 72f, 232f), 0xFFF8BBD0.toInt(), 0xFFEC407A.toInt(), 0xFF8E2352.toInt(), 6f)
            for (k in 0 until 4) c.drawLine(84f + k * 30f, 130f, 92f + k * 26f, 228f, lineP(0x55FFFFFF, 6f))
            gloss(c, ovalPath(128f, 120f, 92f, 34f), 0xFFFFF8E1.toInt(), 0xFFFFE0B2.toInt(), 0xFF8D5A2B.toInt(), 5f)
            gloss(c, ovalPath(128f, 84f, 66f, 30f), 0xFFFFF8E1.toInt(), 0xFFFFE0B2.toInt(), 0xFF8D5A2B.toInt(), 5f)
            gloss(c, ovalPath(128f, 52f, 38f, 24f), 0xFFFFF8E1.toInt(), 0xFFFFE0B2.toInt(), 0xFF8D5A2B.toInt(), 5f)
            disc(c, 128f, 26f, 14f, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 3f)
        })
        add(id++, fd, "Fries", "fries chips potato fast food snack", live = 2, art = { c, _ ->
            for (k in 0 until 7) { val x = 62f + k * 22f; gloss(c, roundRect(x, 28f + (k % 3) * 10f, x + 18f, 150f, 4f), 0xFFFFF176.toInt(), 0xFFFFC107.toInt(), 0xFF8A5A00.toInt(), 3f) }
            gloss(c, poly(44f, 112f, 212f, 112f, 196f, 236f, 60f, 236f), 0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 6f)
            gloss(c, ovalPath(128f, 170f, 40f, 30f), 0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFF8A5A00.toInt(), 3f)
        })

        // ------------------------------------------------------------ transport
        val tr = "Transport"
        add(id++, tr, "Car", "car vehicle drive auto automobile road transport", live = 3, art = { c, _ ->
            gloss(c, Path().apply { moveTo(66f, 110f); lineTo(100f, 66f); lineTo(172f, 66f); lineTo(206f, 110f); close() }, 0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 6f)
            c.drawPath(poly(80f, 106f, 106f, 76f, 124f, 76f, 124f, 106f), fillP().apply { color = 0xFFB3E5FC.toInt() })
            c.drawPath(poly(134f, 106f, 134f, 76f, 168f, 76f, 192f, 106f), fillP().apply { color = 0xFFB3E5FC.toInt() })
            gloss(c, roundRect(14f, 104f, 242f, 178f, 24f), 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 6f)
            c.drawRoundRect(RectF(210f, 118f, 236f, 136f), 6f, 6f, fillP().apply { color = 0xFFFFF59D.toInt() })
            disc(c, 70f, 180f, 30f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 70f, 180f, 12f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
            disc(c, 186f, 180f, 30f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 186f, 180f, 12f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
        })
        add(id++, tr, "Bus", "bus school public transport travel yellow", live = 3, art = { c, _ ->
            gloss(c, roundRect(14f, 54f, 242f, 190f, 22f), 0xFFFFEE58.toInt(), 0xFFFFB300.toInt(), 0xFF8A5A00.toInt(), 6f)
            for (k in 0 until 4) gloss(c, roundRect(26f + k * 46f, 74f, 62f + k * 46f, 118f, 6f), 0xFFE1F5FE.toInt(), 0xFF4FC3F7.toInt(), 0xFF0277BD.toInt(), 3f)
            c.drawRect(14f, 140f, 242f, 150f, fillP().apply { color = 0xFF8A5A00.toInt() })
            c.drawRoundRect(RectF(222f, 160f, 240f, 174f), 4f, 4f, fillP().apply { color = 0xFFFFF59D.toInt() })
            disc(c, 68f, 194f, 26f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 68f, 194f, 10f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
            disc(c, 188f, 194f, 26f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 188f, 194f, 10f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
        })
        add(id++, tr, "Plane", "plane airplane flight fly travel airport holiday", live = 7, art = { c, _ ->
            c.save(); c.rotate(-30f, 128f, 128f)
            gloss(c, Path().apply { moveTo(20f, 128f); quadTo(20f, 108f, 60f, 106f); lineTo(206f, 106f); quadTo(246f, 108f, 246f, 128f); quadTo(246f, 148f, 206f, 150f); lineTo(60f, 150f); quadTo(20f, 148f, 20f, 128f); close() }, WHITE, 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 6f)
            gloss(c, poly(100f, 112f, 150f, 112f, 124f, 16f, 100f, 16f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 5f)
            gloss(c, poly(100f, 146f, 150f, 146f, 124f, 240f, 100f, 240f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 5f)
            gloss(c, poly(34f, 110f, 62f, 110f, 54f, 66f, 34f, 66f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 4f)
            for (k in 0 until 5) dot(c, 100f + k * 22f, 126f, 6f, 0xFF4FC3F7.toInt())
            c.restore()
        })
        add(id++, tr, "Rocket", "rocket space launch spaceship startup fast", live = 2, frames = 2, fps = 6f, art = { c, f ->
            val fl = if (f % 2 == 0) 1f else 0.75f
            gloss(c, Path().apply { moveTo(128f, 208f); quadTo(104f, 250f * fl + 4f, 128f, 252f * fl + 6f); quadTo(152f, 250f * fl + 4f, 128f, 208f); close() }, 0xFFFFF176.toInt(), 0xFFFF6F00.toInt(), 0xFFB23C00.toInt(), 3f)
            gloss(c, poly(76f, 150f, 30f, 214f, 94f, 196f), 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 5f)
            gloss(c, poly(180f, 150f, 226f, 214f, 162f, 196f), 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 5f)
            gloss(c, Path().apply { moveTo(128f, 10f); cubicTo(196f, 52f, 190f, 150f, 176f, 214f); lineTo(80f, 214f); cubicTo(66f, 150f, 60f, 52f, 128f, 10f); close() }, WHITE, 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 6f)
            gloss(c, Path().apply { moveTo(128f, 10f); cubicTo(160f, 30f, 176f, 56f, 180f, 84f); lineTo(76f, 84f); cubicTo(80f, 56f, 96f, 30f, 128f, 10f); close() }, 0xFFEF5350.toInt(), 0xFFB71C1C.toInt(), 0xFF7F0000.toInt(), 4f)
            disc(c, 128f, 120f, 26f, 0xFF81D4FA.toInt(), 0xFF0277BD.toInt(), 0xFF01579B.toInt(), 5f)
        })
        add(id++, tr, "Sailboat", "sailboat boat ship sea sail water travel", live = 3, art = { c, _ ->
            c.drawLine(124f, 28f, 124f, 186f, lineP(0xFF5D4037.toInt(), 8f))
            gloss(c, poly(132f, 34f, 132f, 168f, 216f, 168f), WHITE, 0xFFE0E0E0.toInt(), 0xFF757575.toInt(), 5f)
            gloss(c, poly(116f, 58f, 116f, 168f, 54f, 168f), 0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 5f)
            gloss(c, Path().apply { moveTo(30f, 178f); lineTo(226f, 178f); lineTo(196f, 220f); lineTo(60f, 220f); close() }, 0xFF8D6E63.toInt(), 0xFF4E342E.toInt(), 0xFF2B1A14.toInt(), 6f)
            c.drawPath(Path().apply { moveTo(10f, 236f); quadTo(40f, 218f, 70f, 236f); quadTo(100f, 254f, 130f, 236f); quadTo(160f, 218f, 190f, 236f); quadTo(220f, 254f, 246f, 236f) }, lineP(0xFF4FC3F7.toInt(), 7f))
        })
        add(id++, tr, "Bicycle", "bicycle bike cycle ride sport transport", live = 3, art = { c, _ ->
            val tyre = lineP(0xFF263238.toInt(), 10f)
            c.drawCircle(60f, 164f, 46f, tyre); c.drawCircle(196f, 164f, 46f, tyre)
            val fr = lineP(0xFFEF5350.toInt(), 10f)
            c.drawLine(60f, 164f, 112f, 164f, fr); c.drawLine(112f, 164f, 90f, 96f, fr); c.drawLine(90f, 96f, 168f, 96f, fr)
            c.drawLine(168f, 96f, 112f, 164f, fr); c.drawLine(168f, 96f, 196f, 164f, fr); c.drawLine(168f, 96f, 156f, 60f, fr)
            c.drawLine(138f, 56f, 176f, 56f, lineP(INK, 9f)); c.drawLine(72f, 84f, 106f, 84f, lineP(INK, 12f)); c.drawLine(90f, 96f, 90f, 84f, fr)
            dot(c, 112f, 164f, 12f, 0xFF90A4AE.toInt())
        })
        add(id++, tr, "Train", "train railway rail metro station travel transport", live = 2, art = { c, _ ->
            gloss(c, roundRect(48f, 24f, 208f, 200f, 36f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 6f)
            gloss(c, roundRect(66f, 48f, 190f, 118f, 14f), 0xFFE1F5FE.toInt(), 0xFF4FC3F7.toInt(), 0xFF0277BD.toInt(), 4f)
            c.drawLine(128f, 48f, 128f, 118f, lineP(0xFF0D3C7A.toInt(), 5f))
            dot(c, 80f, 160f, 14f, 0xFFFFF59D.toInt()); dot(c, 176f, 160f, 14f, 0xFFFFF59D.toInt())
            c.drawRect(100f, 148f, 156f, 164f, fillP().apply { color = 0xFFFFB74D.toInt() })
            c.drawLine(30f, 226f, 226f, 226f, lineP(0xFF616161.toInt(), 8f))
            c.drawLine(80f, 204f, 60f, 244f, lineP(0xFF8D6E63.toInt(), 6f)); c.drawLine(176f, 204f, 196f, 244f, lineP(0xFF8D6E63.toInt(), 6f))
        })
        add(id++, tr, "Hot air balloon", "hot air balloon travel fly sky adventure", live = 7, art = { c, _ ->
            val balloon = Path().apply { moveTo(128f, 14f); cubicTo(250f, 20f, 232f, 150f, 150f, 178f); lineTo(106f, 178f); cubicTo(24f, 150f, 6f, 20f, 128f, 14f); close() }
            gloss(c, balloon, 0xFFEF5350.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt(), 6f)
            c.save(); c.clipPath(balloon)
            c.drawOval(RectF(88f, 0f, 168f, 190f), fillP().apply { color = 0xFFFFEE58.toInt() })
            c.drawOval(RectF(112f, 0f, 144f, 190f), fillP().apply { color = 0xFF42A5F5.toInt() })
            c.restore()
            c.drawPath(balloon, lineP(0xFF7F0000.toInt(), 6f))
            c.drawLine(108f, 178f, 100f, 206f, lineP(0xFF5D4037.toInt(), 4f)); c.drawLine(148f, 178f, 156f, 206f, lineP(0xFF5D4037.toInt(), 4f))
            gloss(c, roundRect(92f, 206f, 164f, 244f, 8f), 0xFFA1887F.toInt(), 0xFF6D4C41.toInt(), 0xFF3E2723.toInt(), 5f)
        })
        add(id++, tr, "Truck", "truck lorry delivery cargo shipping transport", live = 3, art = { c, _ ->
            gloss(c, roundRect(8f, 54f, 150f, 182f, 10f), 0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF607D8B.toInt(), 6f)
            gloss(c, Path().apply { moveTo(154f, 90f); lineTo(206f, 90f); lineTo(244f, 130f); lineTo(244f, 182f); lineTo(154f, 182f); close() }, 0xFF42A5F5.toInt(), 0xFF1565C0.toInt(), 0xFF0D3C7A.toInt(), 6f)
            c.drawPath(poly(168f, 102f, 202f, 102f, 230f, 130f, 168f, 130f), fillP().apply { color = 0xFFE1F5FE.toInt() })
            disc(c, 56f, 188f, 24f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 56f, 188f, 9f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
            disc(c, 196f, 188f, 24f, 0xFF455A64.toInt(), INK, INK, 5f); disc(c, 196f, 188f, 9f, 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF607D8B.toInt(), 2f)
        })
    }

    private fun food() {}
    private fun transport() {}
}
