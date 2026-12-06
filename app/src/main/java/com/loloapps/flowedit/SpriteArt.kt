package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader

/** The little pictures behind clouds, mist, smoke, leaves and petals. They are drawn white/grey so the effect colour can tint them. */
object SpriteArt {
    private fun puff(c: Canvas, x: Float, y: Float, r: Float, a: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(x, y, r, intArrayOf(Color.argb(a, 255, 255, 255), Color.argb(a * 6 / 10, 255, 255, 255), Color.argb(0, 255, 255, 255)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
    }

    /** A fluffy cloud with a flatter bottom. */
    fun cloud(): Bitmap {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val xs = floatArrayOf(40f, 74f, 112f, 150f, 188f, 216f, 92f, 132f, 168f, 60f, 200f)
        val ys = floatArrayOf(84f, 70f, 56f, 62f, 74f, 88f, 80f, 78f, 82f, 90f, 92f)
        val rs = floatArrayOf(30f, 38f, 44f, 40f, 34f, 24f, 40f, 40f, 34f, 26f, 22f)
        for (i in xs.indices) puff(c, xs[i], ys[i], rs[i], 150)
        for (i in 0 until 6) puff(c, 70f + i * 24f, 72f + (i % 2) * 6f, 28f, 90)
        return bmp
    }

    /** Wispy mist or smoke: a curling ribbon of soft puffs. */
    fun wisp(): Bitmap {
        val s = 192
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = java.util.Random(7)
        for (i in 0 until 26) {
            val u = i / 25f
            val x = 20f + u * (s - 40f) + (rnd.nextFloat() - 0.5f) * 18f
            val y = s / 2f + Math.sin(u * 6.0).toFloat() * 30f * (1f - 0.5f * u) + (rnd.nextFloat() - 0.5f) * 26f
            val r = 14f + rnd.nextFloat() * 30f
            puff(c, x, y, r, 70 + rnd.nextInt(50))
        }
        for (i in 0 until 8) puff(c, 40f + rnd.nextFloat() * 110f, 50f + rnd.nextFloat() * 90f, 30f + rnd.nextFloat() * 25f, 40)
        return bmp
    }

    /** A leaf pointing up, with a darker middle vein. */
    fun leaf(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(s / 2f, 4f)
        path.cubicTo(s * 0.95f, s * 0.25f, s * 0.9f, s * 0.7f, s / 2f, s * 0.9f)
        path.cubicTo(s * 0.1f, s * 0.7f, s * 0.05f, s * 0.25f, s / 2f, 4f)
        path.close()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = android.graphics.LinearGradient(0f, 0f, s.toFloat(), 0f, intArrayOf(Color.rgb(255, 255, 255), Color.rgb(205, 205, 205)), null, Shader.TileMode.CLAMP)
        c.drawPath(path, fill)
        val vein = Paint(Paint.ANTI_ALIAS_FLAG)
        vein.color = Color.rgb(120, 120, 120)
        vein.style = Paint.Style.STROKE
        vein.strokeWidth = 2.5f
        c.drawLine(s / 2f, 8f, s / 2f, s * 0.97f, vein)
        vein.strokeWidth = 1.6f
        for (i in 1..4) {
            val y = s * (0.18f + i * 0.15f)
            c.drawLine(s / 2f, y, s * 0.78f, y - s * 0.1f, vein)
            c.drawLine(s / 2f, y, s * 0.22f, y - s * 0.1f, vein)
        }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG)
        edge.color = Color.rgb(150, 150, 150)
        edge.style = Paint.Style.STROKE
        edge.strokeWidth = 2f
        c.drawPath(path, edge)
        return bmp
    }

    /** A soft rounded petal, lighter in the middle. */
    fun petal(): Bitmap {
        val s = 64
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(s / 2f, 3f)
        path.cubicTo(s * 0.98f, s * 0.25f, s * 0.85f, s * 0.85f, s / 2f, s * 0.97f)
        path.cubicTo(s * 0.15f, s * 0.85f, s * 0.02f, s * 0.25f, s / 2f, 3f)
        path.close()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = RadialGradient(s / 2f, s * 0.6f, s * 0.55f, intArrayOf(Color.WHITE, Color.rgb(215, 215, 215)), floatArrayOf(0.2f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(path, fill)
        return bmp
    }

    /** A bird in flight seen from the side: two tapered, curved wings and a small body, like a gull. */
    fun bird(): Bitmap {
        val w = 96
        val h = 48
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.WHITE
        paint.style = Paint.Style.FILL
        for (side in 0..1) {
            fun fx(x: Float) = if (side == 0) x else w - x
            val path = Path()
            path.moveTo(fx(48f), 28f)
            path.cubicTo(fx(38f), 9f, fx(18f), 5f, fx(3f), 15f)
            path.cubicTo(fx(16f), 13f, fx(30f), 19f, fx(45f), 37f)
            path.close()
            c.drawPath(path, paint)
        }
        c.drawOval(android.graphics.RectF(43.5f, 25f, 52.5f, 39f), paint)
        return bmp
    }

    fun forKind(kind: SpriteKind): Bitmap = when (kind) {
        SpriteKind.BIRD -> bird()
        SpriteKind.CLOUD -> cloud()
        SpriteKind.WISP -> wisp()
        SpriteKind.LEAF -> leaf()
        else -> petal()
    }
}
