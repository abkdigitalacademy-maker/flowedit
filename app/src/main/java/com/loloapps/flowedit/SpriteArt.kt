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

    private fun stroke(w: Float, a: Int = 255): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(a, 255, 255, 255)
        p.style = Paint.Style.STROKE
        p.strokeWidth = w
        p.strokeCap = Paint.Cap.ROUND
        return p
    }

    private fun fillPaint(a: Int = 255): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(a, 255, 255, 255)
        p.style = Paint.Style.FILL
        return p
    }

    private fun poly(c: Canvas, pts: FloatArray, paint: Paint) {
        val path = Path()
        path.moveTo(pts[0], pts[1])
        var i = 2
        while (i + 1 < pts.size) { path.lineTo(pts[i], pts[i + 1]); i += 2 }
        path.close()
        c.drawPath(path, paint)
    }

    /** A snowflake crystal: six arms, each with two little side branches. */
    fun flake(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val arm = stroke(4f)
        val br = stroke(3f)
        c.save()
        c.translate(s / 2f, s / 2f)
        for (k in 0 until 6) {
            c.drawLine(0f, 0f, 0f, -42f, arm)
            c.drawLine(0f, -16f, -9f, -26f, br)
            c.drawLine(0f, -16f, 9f, -26f, br)
            c.drawLine(0f, -29f, -7f, -37f, br)
            c.drawLine(0f, -29f, 7f, -37f, br)
            c.rotate(60f)
        }
        c.restore()
        c.drawCircle(s / 2f, s / 2f, 4.5f, fillPaint())
        return bmp
    }

    /** A simple six-pointed snow star with fat tapered points. */
    fun star6(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val f = fillPaint()
        c.save()
        c.translate(s / 2f, s / 2f)
        for (k in 0 until 6) {
            poly(c, floatArrayOf(0f, -44f, 6f, -8f, 0f, 0f, -6f, -8f), f)
            c.rotate(60f)
        }
        c.restore()
        c.drawCircle(s / 2f, s / 2f, 9f, f)
        return bmp
    }

    /** A hard little ball (hail, ice pellet) with a brighter spot. */
    fun pellet(): Bitmap {
        val s = 48
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(s * 0.4f, s * 0.38f, s * 0.6f, intArrayOf(Color.WHITE, Color.rgb(225, 225, 225), Color.rgb(170, 170, 170)), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(s / 2f, s / 2f, s * 0.46f, p)
        return bmp
    }

    private fun veins(c: Canvas, s: Int) {
        val v = stroke(2f, 170)
        v.color = Color.argb(170, 110, 110, 110)
        c.drawLine(s / 2f, s * 0.15f, s / 2f, s * 0.97f, v)
    }

    /** A maple leaf with five points. */
    fun maple(): Bitmap {
        val s = 100
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fill = fillPaint()
        fill.shader = android.graphics.LinearGradient(0f, 0f, s.toFloat(), 0f, intArrayOf(Color.WHITE, Color.rgb(205, 205, 205)), null, Shader.TileMode.CLAMP)
        poly(c, floatArrayOf(50f, 4f, 58f, 22f, 70f, 16f, 68f, 36f, 88f, 30f, 80f, 46f, 96f, 56f, 74f, 64f, 78f, 80f, 58f, 74f, 52f, 96f, 48f, 96f, 42f, 74f, 22f, 80f, 26f, 64f, 4f, 56f, 20f, 46f, 12f, 30f, 32f, 36f, 30f, 16f, 42f, 22f), fill)
        val v = Paint(Paint.ANTI_ALIAS_FLAG)
        v.color = Color.argb(170, 110, 110, 110)
        v.style = Paint.Style.STROKE
        v.strokeWidth = 2f
        c.drawLine(50f, 94f, 50f, 14f, v)
        c.drawLine(50f, 70f, 24f, 56f, v)
        c.drawLine(50f, 70f, 76f, 56f, v)
        c.drawLine(50f, 52f, 26f, 36f, v)
        c.drawLine(50f, 52f, 74f, 36f, v)
        return bmp
    }

    /** An oak leaf: rounded lobes along a middle vein. */
    fun oak(): Bitmap {
        val s = 100
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val f = fillPaint()
        f.shader = android.graphics.LinearGradient(0f, 0f, s.toFloat(), 0f, intArrayOf(Color.WHITE, Color.rgb(208, 208, 208)), null, Shader.TileMode.CLAMP)
        val xs = floatArrayOf(50f, 35f, 65f, 33f, 67f, 38f, 62f, 50f, 50f, 50f)
        val ys = floatArrayOf(14f, 28f, 28f, 46f, 46f, 64f, 64f, 48f, 78f, 30f)
        val rs = floatArrayOf(12f, 12f, 12f, 13f, 13f, 11f, 11f, 18f, 9f, 14f)
        for (i in xs.indices) c.drawCircle(xs[i], ys[i], rs[i], f)
        val v = Paint(Paint.ANTI_ALIAS_FLAG)
        v.color = Color.argb(170, 110, 110, 110)
        v.style = Paint.Style.STROKE
        v.strokeWidth = 2.5f
        c.drawLine(50f, 96f, 50f, 10f, v)
        return bmp
    }

    /** A round green leaf (birch, aspen) with a short point. */
    fun roundLeaf(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(48f, 4f)
        path.cubicTo(96f, 36f, 88f, 86f, 48f, 90f)
        path.cubicTo(8f, 86f, 0f, 36f, 48f, 4f)
        path.close()
        val f = fillPaint()
        f.shader = android.graphics.LinearGradient(0f, 0f, s.toFloat(), 0f, intArrayOf(Color.WHITE, Color.rgb(210, 210, 210)), null, Shader.TileMode.CLAMP)
        c.drawPath(path, f)
        veins(c, s)
        return bmp
    }

    /** A dry leaf, curled and bent to one side. */
    fun dryLeaf(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(46f, 4f)
        path.cubicTo(82f, 20f, 72f, 62f, 54f, 92f)
        path.cubicTo(52f, 70f, 20f, 58f, 28f, 32f)
        path.cubicTo(32f, 20f, 42f, 12f, 46f, 4f)
        path.close()
        val f = fillPaint()
        f.shader = android.graphics.LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), intArrayOf(Color.WHITE, Color.rgb(190, 190, 190)), null, Shader.TileMode.CLAMP)
        c.drawPath(path, f)
        val v = Paint(Paint.ANTI_ALIAS_FLAG)
        v.color = Color.argb(170, 110, 110, 110)
        v.style = Paint.Style.STROKE
        v.strokeWidth = 2f
        val vein = Path()
        vein.moveTo(48f, 90f)
        vein.cubicTo(50f, 60f, 44f, 36f, 46f, 10f)
        c.drawPath(vein, v)
        return bmp
    }

    /** A feather: a curved quill with fine barbs. */
    fun feather(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(48f, 2f)
        path.cubicTo(88f, 26f, 80f, 70f, 52f, 94f)
        path.cubicTo(20f, 76f, 8f, 30f, 48f, 2f)
        path.close()
        val f = fillPaint(235)
        c.drawPath(path, f)
        val v = Paint(Paint.ANTI_ALIAS_FLAG)
        v.color = Color.argb(190, 120, 120, 120)
        v.style = Paint.Style.STROKE
        v.strokeWidth = 2.5f
        c.drawLine(50f, 96f, 48f, 6f, v)
        v.strokeWidth = 1.2f
        for (i in 1..8) {
            val y = 12f + i * 9f
            c.drawLine(49f, y, 49f + 22f - i, y - 9f, v)
            c.drawLine(49f, y, 49f - 22f + i, y - 9f, v)
        }
        return bmp
    }

    /** A sheet of paper with lines of writing and a bent corner. */
    fun paper(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        poly(c, floatArrayOf(18f, 6f, 70f, 6f, 82f, 18f, 82f, 90f, 18f, 90f), fillPaint())
        val v = Paint(Paint.ANTI_ALIAS_FLAG)
        v.color = Color.argb(150, 120, 120, 120)
        v.style = Paint.Style.STROKE
        v.strokeWidth = 2f
        for (i in 0 until 7) c.drawLine(26f, 24f + i * 9f, 74f - (i % 3) * 8f, 24f + i * 9f, v)
        poly(c, floatArrayOf(70f, 6f, 70f, 18f, 82f, 18f), fillPaint(0).also { it.color = Color.argb(255, 190, 190, 190) })
        return bmp
    }

    /** A raindrop or water droplet: round at the bottom, pointed at the top, with a bright spot. */
    fun drop(): Bitmap {
        val w = 48
        val h = 72
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val path = Path()
        path.moveTo(24f, 2f)
        path.cubicTo(28f, 22f, 44f, 38f, 44f, 52f)
        path.cubicTo(44f, 64f, 35f, 70f, 24f, 70f)
        path.cubicTo(13f, 70f, 4f, 64f, 4f, 52f)
        path.cubicTo(4f, 38f, 20f, 22f, 24f, 2f)
        path.close()
        val f = Paint(Paint.ANTI_ALIAS_FLAG)
        f.shader = RadialGradient(18f, 46f, 40f, intArrayOf(Color.argb(255, 255, 255, 255), Color.argb(190, 230, 230, 230), Color.argb(120, 200, 200, 200)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(path, f)
        val hi = Paint(Paint.ANTI_ALIAS_FLAG)
        hi.color = Color.WHITE
        c.drawOval(android.graphics.RectF(13f, 40f, 21f, 54f), hi)
        return bmp
    }

    /** A thin ring (for splashes, ripples and shock waves). */
    fun ring(): Bitmap {
        val s = 128
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val soft = stroke(7f, 90)
        c.drawCircle(s / 2f, s / 2f, 56f, soft)
        c.drawCircle(s / 2f, s / 2f, 56f, stroke(3f))
        return bmp
    }

    /** A four-pointed twinkle with a soft glow behind it. */
    fun spark(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        puff(c, s / 2f, s / 2f, 34f, 90)
        poly(c, floatArrayOf(48f, 0f, 54f, 42f, 96f, 48f, 54f, 54f, 48f, 96f, 42f, 54f, 0f, 48f, 42f, 42f), fillPaint())
        return bmp
    }

    /** A dandelion seed: a thin stem with a fluffy top. */
    fun seed(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val st = stroke(2.5f)
        c.drawLine(48f, 92f, 48f, 44f, st)
        val fine = stroke(1.6f, 220)
        for (k in 0 until 9) {
            val a = (-80f + k * 20f) * 0.0174533f
            c.drawLine(48f, 44f, 48f + Math.sin(a.toDouble()).toFloat() * 36f, 44f - Math.cos(a.toDouble()).toFloat() * 36f, fine)
        }
        c.drawCircle(48f, 44f, 4f, fillPaint())
        return bmp
    }

    /** A butterfly seen from above with its wings open. */
    fun butterfly(): Bitmap {
        val s = 96
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val f = fillPaint(235)
        for (side in 0..1) {
            c.save()
            if (side == 1) c.scale(-1f, 1f, 48f, 48f)
            c.drawOval(android.graphics.RectF(50f, 8f, 92f, 50f), f)
            c.drawOval(android.graphics.RectF(52f, 46f, 82f, 84f), f)
            c.restore()
        }
        val body = fillPaint()
        c.drawOval(android.graphics.RectF(45f, 20f, 51f, 80f), body)
        val dark = Paint(Paint.ANTI_ALIAS_FLAG)
        dark.color = Color.argb(120, 110, 110, 110)
        dark.style = Paint.Style.STROKE
        dark.strokeWidth = 2f
        c.drawCircle(70f, 30f, 9f, dark)
        c.drawCircle(26f, 30f, 9f, dark)
        return bmp
    }

    /** A bat with its wings spread. */
    fun bat(): Bitmap {
        val w = 96
        val h = 56
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val f = fillPaint()
        poly(c, floatArrayOf(48f, 22f, 40f, 8f, 32f, 18f, 4f, 8f, 14f, 30f, 8f, 44f, 26f, 38f, 36f, 50f, 43f, 38f, 48f, 46f, 53f, 38f, 60f, 50f, 70f, 38f, 88f, 44f, 82f, 30f, 92f, 8f, 64f, 18f, 56f, 8f), f)
        c.drawOval(android.graphics.RectF(42f, 18f, 54f, 42f), f)
        return bmp
    }

    /** A tiny flying insect with see-through wings. */
    fun bug(): Bitmap {
        val s = 48
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wing = fillPaint(120)
        c.drawOval(android.graphics.RectF(6f, 10f, 24f, 30f), wing)
        c.drawOval(android.graphics.RectF(24f, 10f, 42f, 30f), wing)
        c.drawOval(android.graphics.RectF(20f, 16f, 28f, 40f), fillPaint())
        return bmp
    }

    fun forKind(kind: SpriteKind): Bitmap = when (kind) {
        SpriteKind.BIRD -> bird()
        SpriteKind.CLOUD -> cloud()
        SpriteKind.WISP -> wisp()
        SpriteKind.LEAF -> leaf()
        SpriteKind.FLAKE -> flake()
        SpriteKind.STAR6 -> star6()
        SpriteKind.PELLET -> pellet()
        SpriteKind.MAPLE -> maple()
        SpriteKind.OAK -> oak()
        SpriteKind.ROUND_LEAF -> roundLeaf()
        SpriteKind.DRY_LEAF -> dryLeaf()
        SpriteKind.FEATHER -> feather()
        SpriteKind.PAPER -> paper()
        SpriteKind.DROP -> drop()
        SpriteKind.RING -> ring()
        SpriteKind.SPARK -> spark()
        SpriteKind.SEED -> seed()
        SpriteKind.BUTTERFLY -> butterfly()
        SpriteKind.BAT -> bat()
        SpriteKind.BUG -> bug()
        else -> petal()
    }
}
