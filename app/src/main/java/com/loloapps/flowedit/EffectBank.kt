package com.loloapps.flowedit

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val TAU = 6.2831855f
private const val ASP = 1.7778f
private val WHITE = 0xFFFFFFFF.toInt()
private val BLACK = 0xFF000000.toInt()

private val AUTUMN = intArrayOf(0xFFB5651D.toInt(), 0xFFD9822B.toInt(), 0xFFE0B030.toInt(), 0xFF9C3D1E.toInt(), 0xFFC0392B.toInt())
private val GREENS = intArrayOf(0xFF4C9A2A.toInt(), 0xFF6DBE45.toInt(), 0xFF2E7D32.toInt(), 0xFFA5D66B.toInt())
private val DRYS = intArrayOf(0xFF8B5A2B.toInt(), 0xFFA0703A.toInt(), 0xFF6B4423.toInt(), 0xFFB8860B.toInt())
private val PINKS = intArrayOf(0xFFF9B8D0.toInt(), 0xFFFFD6E4.toInt(), 0xFFF58BB0.toInt(), 0xFFFFE9F0.toInt())
private val ROSES = intArrayOf(0xFFD42A4A.toInt(), 0xFFB01E3C.toInt(), 0xFFE5566E.toInt())
private val WHITES = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF4F4.toInt(), 0xFFF6F0FF.toInt())
private val RAINBOW = intArrayOf(0xFFFF3B3B.toInt(), 0xFFFF9A1F.toInt(), 0xFFFFE23B.toInt(), 0xFF3BE05A.toInt(), 0xFF3BA8FF.toInt(), 0xFFB05CFF.toInt())

private fun hash(i: Int, k: Int): Float {
    val v = sin(i * 12.9898 + k * 78.233) * 43758.5453
    return (v - floor(v)).toFloat()
}

private fun fract(v: Float): Float = v - floor(v)

private fun mixc(a: Int, b: Int, f: Float): Int {
    val ff = f.coerceIn(0f, 1f)
    fun ch(sh: Int): Int {
        val x = (a shr sh) and 0xFF
        val y = (b shr sh) and 0xFF
        return (x + (y - x) * ff).toInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** Everything one effect needs while its pieces are being worked out. */
private class C(val e: Effect, val t: Float, val out: MutableList<Sprite>) {
    val sp = 0.4f + e.speed * 1.6f
    val g = e.intensity
    val col = e.tint
    val own = e.colour != 0
    val style = e.style
    /** Seconds since the effect began. */
    val lt = max(0f, t - e.startSec)

    fun mx(u: Float) = e.x + (u - 0.5f) * e.w
    fun my(v: Float) = e.y + (v - 0.5f) * e.h
    /** The effect's own colour, unless the person chose a colour. */
    fun or(c: Int): Int = if (own) col else c

    fun add(k: SpriteKind, x: Float, y: Float, size: Float, len: Float, ang: Float, a: Float, color: Int) {
        if (a <= 0.003f) return
        out.add(Sprite(k, x, y, size, len, ang, if (a > 1f) 1f else a, color))
    }
    fun fill(a: Float, color: Int = col) = add(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, a, color)
    fun vig(a: Float, color: Int = col) = add(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, a, color)
    fun dot(x: Float, y: Float, size: Float, a: Float, color: Int = col) = add(SpriteKind.DOT, x, y, size, 0f, 0f, a, color)
    fun glow(x: Float, y: Float, size: Float, a: Float, color: Int = col) = add(SpriteKind.GLOW, x, y, size, 0f, 0f, a, color)
    /** A hard rectangle: [w] wide and [h] tall, as shares of the frame height. */
    fun block(x: Float, y: Float, w: Float, h: Float, a: Float, color: Int = col, ang: Float = 0f) = add(SpriteKind.BLOCK, x, y, w, h, ang, a, color)
    /** A soft line from (x0, y0) to (x1, y1), both as shares of the frame. [th] is its thickness. */
    fun seg(x0: Float, y0: Float, x1: Float, y1: Float, th: Float, a: Float, color: Int = col) {
        val du = (x1 - x0) * ASP
        val dv = y1 - y0
        val len = sqrt(du * du + dv * dv)
        if (len < 0.0005f) return
        add(SpriteKind.STREAK, (x0 + x1) / 2f, (y0 + y1) / 2f, th, len, atan2(du, -dv) * 57.29578f, a, color)
    }
}

private fun pal(c: C, p: IntArray): (Int) -> Int = { i -> if (c.own) c.col else p[i % p.size] }

private fun fallK(
    c: C, n: Int, kindOf: (Int) -> SpriteKind, sMin: Float, sMax: Float, vMin: Float, vMax: Float,
    wind: Float, sway: Float, spin: Float, aMin: Float, aMax: Float, colorOf: (Int) -> Int,
    up: Boolean = false, flip: Boolean = false, tall: Float = 1f
) {
    val windTot = wind + c.e.lean * 0.3f
    for (i in 0 until n) {
        val v = (vMin + (vMax - vMin) * hash(i, 5)) * c.sp
        val yy = fract(hash(i, 2) + v * c.t)
        val y = if (up) 1f - yy else yy
        val x = fract(hash(i, 1) + windTot * c.sp * c.t * (0.6f + 0.8f * hash(i, 3)) + sin(c.t * (0.5f + hash(i, 3)) + i) * sway)
        val s = sMin + (sMax - sMin) * hash(i, 4)
        val a = aMin + (aMax - aMin) * hash(i, 6)
        val wob = if (flip) 0.55f + 0.45f * abs(sin(c.t * (1.2f + hash(i, 3)) + i)) else 1f
        val ang = if (spin == 0f) 0f else c.t * spin * (40f + 80f * hash(i, 8)) * (if (i % 2 == 0) 1f else -1f) + hash(i, 9) * 360f
        c.add(kindOf(i), c.mx(x), c.my(y), s * wob, s * tall, ang, a, colorOf(i))
    }
}

private fun fall(
    c: C, n: Int, kind: SpriteKind, sMin: Float, sMax: Float, vMin: Float, vMax: Float,
    wind: Float, sway: Float, spin: Float, aMin: Float, aMax: Float, colorOf: (Int) -> Int,
    up: Boolean = false, flip: Boolean = false, tall: Float = 1f
) = fallK(c, n, { _ -> kind }, sMin, sMax, vMin, vMax, wind, sway, spin, aMin, aMax, colorOf, up, flip, tall)

/** Pieces circling round the middle, like a whirl of wind. */
private fun swirl(c: C, n: Int, kindOf: (Int) -> SpriteKind, sMin: Float, sMax: Float, rate: Float, a: Float, colorOf: (Int) -> Int, spin: Float) {
    for (i in 0 until n) {
        val ang = hash(i, 1) * TAU + c.t * (0.5f + 0.6f * hash(i, 3)) * c.sp * rate
        val r = 0.1f + 0.5f * fract(hash(i, 2) + c.t * 0.02f * c.sp)
        val x = 0.5f + cos(ang) * r * 0.9f
        val y = 0.5f + sin(ang) * r * 0.55f
        val s = sMin + (sMax - sMin) * hash(i, 4)
        val rot = if (spin == 0f) 0f else c.t * spin * (40f + 80f * hash(i, 8)) + hash(i, 9) * 360f
        c.add(kindOf(i), c.mx(x), c.my(y), s, s, rot, a * (0.6f + 0.4f * hash(i, 6)), colorOf(i))
    }
}

private fun snow(c: C) {
    val g = c.g
    val white = { _: Int -> c.col }
    when (c.style) {
        1 -> fall(c, (8 + 50 * g).toInt(), SpriteKind.FLAKE, 0.03f, 0.07f, 0.035f, 0.08f, 0f, 0.03f, 0.5f, 0.7f, 1f, white)
        2 -> fall(c, (10 + 60 * g).toInt(), SpriteKind.STAR6, 0.025f, 0.06f, 0.04f, 0.09f, 0f, 0.03f, 0.5f, 0.7f, 1f, white)
        3 -> fall(c, (6 + 30 * g).toInt(), SpriteKind.DOT, 0.04f, 0.1f, 0.03f, 0.07f, 0f, 0.04f, 0f, 0.55f, 0.9f, white)
        4 -> fall(c, (30 + 140 * g).toInt(), SpriteKind.PELLET, 0.006f, 0.016f, 0.25f, 0.45f, 0f, 0.005f, 0f, 0.6f, 1f, white)
        5 -> fallK(c, (14 + 70 * g).toInt(), { i -> when (i % 4) { 0 -> SpriteKind.FLAKE; 1 -> SpriteKind.STAR6; else -> SpriteKind.DOT } }, 0.014f, 0.06f, 0.04f, 0.09f, 0f, 0.03f, 0.4f, 0.65f, 1f, white)
        6 -> {
            fall(c, (60 + 240 * g).toInt(), SpriteKind.DOT, 0.006f, 0.02f, 0.1f, 0.3f, 0.9f, 0.01f, 0f, 0.5f, 1f, white)
            c.fill(0.05f + 0.12f * g, c.col)
        }
        7 -> swirl(c, (30 + 120 * g).toInt(), { i -> if (i % 3 == 0) SpriteKind.FLAKE else SpriteKind.DOT }, 0.008f, 0.04f, 1f, 0.85f, white, 0.3f)
        8 -> {
            fall(c, (3 + 8 * g).toInt(), SpriteKind.DOT, 0.08f, 0.22f, 0.05f, 0.1f, 0f, 0.05f, 0f, 0.2f, 0.42f, white)
            fall(c, 25, SpriteKind.DOT, 0.006f, 0.014f, 0.04f, 0.08f, 0f, 0.02f, 0f, 0.5f, 1f, white)
        }
        9 -> fall(c, (10 + 40 * g).toInt(), SpriteKind.DOT, 0.006f, 0.014f, 0.025f, 0.05f, 0f, 0.03f, 0f, 0.5f, 1f, white)
        else -> Unit
    }
}

private fun rainStreaks(c: C, n: Int, vMin: Float, vMax: Float, lenMin: Float, lenMax: Float, th: Float, slant: Float, aMin: Float, aMax: Float, color: Int = c.col) {
    val deg = slant - c.e.lean * 25f
    val tn = tan(deg * 0.0174533f)
    for (i in 0 until n) {
        val v = (vMin + (vMax - vMin) * hash(i, 5)) * (0.5f + c.sp)
        val y = fract(hash(i, 2) + v * c.t)
        val x = fract(hash(i, 1) - tn * v * c.t / ASP)
        c.add(SpriteKind.STREAK, c.mx(x), c.my(y), th * (0.8f + 0.5f * hash(i, 3)), lenMin + (lenMax - lenMin) * hash(i, 4), deg, aMin + (aMax - aMin) * hash(i, 6), color)
    }
}

private fun splashes(c: C, n: Int, a: Float) {
    for (i in 0 until n) {
        val raw = hash(i, 2) + c.t * (0.7f + 0.8f * hash(i, 3)) * c.sp
        val k = floor(raw).toInt()
        val ph = raw - k
        val s = 0.012f + 0.05f * ph
        c.add(SpriteKind.RING, c.mx(hash(i + k * 31, 1)), c.my(0.7f + 0.28f * hash(i + k * 31, 4)), s, s * 0.32f, 0f, (1f - ph) * a, c.col)
    }
}

/** Droplets that sit on glass and now and then slide down, leaving a thin trail. */
private fun glassDrops(c: C, n: Int, big: Float) {
    for (i in 0 until n) {
        val cyc = 7f + 9f * hash(i, 3)
        val raw = c.t / cyc + hash(i, 2)
        val k = floor(raw).toInt()
        val q = raw - k
        val x = hash(i + k * 17, 1)
        val y0 = 0.05f + 0.8f * hash(i + k * 17, 4)
        val slide = if (q > 0.6f) { val u = (q - 0.6f) / 0.4f; u * u * 0.35f } else 0f
        val s = (0.012f + 0.02f * hash(i, 5)) * big
        val y = y0 + slide
        if (y > 1.05f) continue
        if (slide > 0.02f) c.add(SpriteKind.STREAK, c.mx(x), c.my(y0 + slide / 2f), s * 0.35f, slide, 0f, 0.18f, c.col)
        c.add(SpriteKind.DROP, c.mx(x), c.my(y), s, s * 1.5f, 0f, 0.55f + 0.3f * hash(i, 6), c.col)
    }
}

/** The white flash of lightning at a random moment inside each period. Returns the seconds since it began (negative = not yet). */
private fun strike(c: C, period: Float): Pair<Int, Float> {
    val k = floor(c.t / period).toInt()
    return Pair(k, c.t - k * period - hash(k, 3) * period * 0.6f)
}

private fun strikeLight(local: Float): Float {
    if (local < 0f) return 0f
    var f = exp(-9f * local)
    if (local > 0.16f) f += 0.6f * exp(-9f * (local - 0.16f))
    return f.coerceIn(0f, 1f)
}

/** A jagged bolt from (x0, y0) down to (x1, y1) with a few forks. */
private fun bolt(c: C, seed: Int, x0: Float, y0: Float, x1: Float, y1: Float, a: Float, color: Int) {
    var px = x0
    var py = y0
    val n = 9
    for (k in 1..n) {
        val q = k / n.toFloat()
        val nx = if (k == n) x1 else x0 + (x1 - x0) * q + (hash(seed + k, 1) - 0.5f) * 0.12f
        val ny = y0 + (y1 - y0) * q
        c.seg(px, py, nx, ny, 0.009f, a * 0.7f, color)
        c.seg(px, py, nx, ny, 0.0035f, a, WHITE)
        if (k % 3 == 0) c.seg(nx, ny, nx + (hash(seed + k, 2) - 0.5f) * 0.25f, ny + 0.12f, 0.004f, a * 0.6f, color)
        px = nx
        py = ny
    }
}

private fun rain(c: C) {
    val g = c.g
    when (c.style) {
        1 -> rainStreaks(c, (40 + 200 * g).toInt(), 0.8f, 1.2f, 0.04f, 0.08f, 0.0025f, 4f, 0.25f, 0.5f)
        2 -> {
            rainStreaks(c, (120 + 380 * g).toInt(), 1.2f, 1.9f, 0.06f, 0.12f, 0.004f, 8f, 0.3f, 0.6f)
            c.fill(0.04f + 0.08f * g, 0xFF30384A.toInt())
        }
        3 -> rainStreaks(c, (70 + 280 * g).toInt(), 1.1f, 1.6f, 0.06f, 0.11f, 0.003f, 28f, 0.3f, 0.6f)
        4 -> rainStreaks(c, (60 + 200 * g).toInt(), 0.45f, 0.8f, 0.015f, 0.03f, 0.002f, 3f, 0.2f, 0.4f)
        5 -> {
            rainStreaks(c, (150 + 350 * g).toInt(), 1.4f, 2.1f, 0.07f, 0.14f, 0.0045f, 12f, 0.3f, 0.6f)
            c.fill(0.03f + 0.07f * g, 0xFF3A5A4A.toInt())
        }
        6 -> {
            rainStreaks(c, (50 + 180 * g).toInt(), 1f, 1.5f, 0.05f, 0.1f, 0.003f, 6f, 0.3f, 0.55f)
            splashes(c, (8 + 22 * g).toInt(), 0.55f)
        }
        7 -> glassDrops(c, (12 + 40 * g).toInt(), 1f)
        8 -> {
            rainStreaks(c, (100 + 300 * g).toInt(), 1.3f, 2f, 0.06f, 0.12f, 0.0035f, 14f, 0.3f, 0.6f)
            val st = strike(c, 4.5f / (0.5f + c.e.speed * 1.5f))
            val f = strikeLight(st.second)
            c.fill(g * 0.85f * f, WHITE)
            if (f > 0.05f) bolt(c, st.first * 7, 0.2f + 0.6f * hash(st.first, 5), 0f, 0.2f + 0.6f * hash(st.first, 6), 0.6f, f, 0xFFBFD8FF.toInt())
        }
        9 -> {
            rainStreaks(c, (30 + 100 * g).toInt(), 0.9f, 1.3f, 0.05f, 0.09f, 0.003f, 6f, 0.25f, 0.45f)
            glassDrops(c, (4 + 10 * g).toInt(), 2.2f)
        }
        else -> Unit
    }
}

private fun leaves(c: C) {
    val g = c.g
    when (c.style) {
        1 -> fall(c, (6 + 30 * g).toInt(), SpriteKind.MAPLE, 0.04f, 0.085f, 0.04f, 0.09f, 0.04f, 0.06f, 0.5f, 0.9f, 1f, pal(c, AUTUMN), flip = true)
        2 -> fall(c, (6 + 30 * g).toInt(), SpriteKind.OAK, 0.04f, 0.085f, 0.04f, 0.09f, 0.04f, 0.06f, 0.5f, 0.9f, 1f, pal(c, DRYS), flip = true)
        3 -> fall(c, (6 + 30 * g).toInt(), SpriteKind.ROUND_LEAF, 0.035f, 0.075f, 0.04f, 0.09f, 0.04f, 0.06f, 0.5f, 0.9f, 1f, pal(c, GREENS), flip = true)
        4 -> fall(c, (8 + 36 * g).toInt(), SpriteKind.DRY_LEAF, 0.03f, 0.07f, 0.03f, 0.08f, 0.15f, 0.05f, 0.7f, 0.85f, 1f, pal(c, DRYS), flip = true)
        5 -> fallK(c, (8 + 40 * g).toInt(), { i -> when (i % 4) { 0 -> SpriteKind.MAPLE; 1 -> SpriteKind.OAK; 2 -> SpriteKind.LEAF; else -> SpriteKind.DRY_LEAF } }, 0.035f, 0.08f, 0.04f, 0.09f, 0.05f, 0.06f, 0.5f, 0.9f, 1f, pal(c, AUTUMN), flip = true)
        6 -> fallK(c, (10 + 50 * g).toInt(), { i -> if (i % 2 == 0) SpriteKind.MAPLE else SpriteKind.DRY_LEAF }, 0.03f, 0.07f, 0.03f, 0.07f, 0.7f, 0.04f, 1.2f, 0.9f, 1f, pal(c, AUTUMN), flip = true)
        7 -> swirl(c, (14 + 50 * g).toInt(), { i -> if (i % 2 == 0) SpriteKind.MAPLE else SpriteKind.LEAF }, 0.03f, 0.065f, 1f, 0.95f, pal(c, AUTUMN), 1.4f)
        8 -> {
            fall(c, (2 + 5 * g).toInt(), SpriteKind.MAPLE, 0.16f, 0.32f, 0.06f, 0.12f, 0.05f, 0.06f, 0.3f, 0.3f, 0.55f, pal(c, AUTUMN), flip = true)
            fall(c, 12, SpriteKind.LEAF, 0.03f, 0.06f, 0.04f, 0.08f, 0.04f, 0.05f, 0.5f, 0.9f, 1f, pal(c, AUTUMN), flip = true)
        }
        else -> Unit
    }
}

private fun petals(c: C) {
    val g = c.g
    val n = (8 + 50 * g).toInt()
    when (c.style) {
        1 -> fall(c, n, SpriteKind.PETAL, 0.02f, 0.04f, 0.04f, 0.08f, 0.05f, 0.06f, 0.6f, 0.85f, 1f, pal(c, PINKS), flip = true, tall = 1.4f)
        2 -> fall(c, n, SpriteKind.PETAL, 0.025f, 0.045f, 0.04f, 0.08f, 0.05f, 0.06f, 0.6f, 0.9f, 1f, pal(c, ROSES), flip = true, tall = 1.4f)
        3 -> fall(c, n, SpriteKind.PETAL, 0.02f, 0.04f, 0.04f, 0.08f, 0.05f, 0.06f, 0.6f, 0.9f, 1f, pal(c, WHITES), flip = true, tall = 1.4f)
        4 -> fall(c, n, SpriteKind.PETAL, 0.02f, 0.04f, 0.03f, 0.07f, 0.6f, 0.04f, 1f, 0.85f, 1f, pal(c, PINKS), flip = true, tall = 1.4f)
        else -> Unit
    }
}

private fun wisps(c: C, n: Int, rise: Boolean, side: Float, wMin: Float, wMax: Float, aScale: Float, color: Int, rate: Float, cx: Float = -1f) {
    for (i in 0 until n) {
        val life = fract(hash(i, 2) + rate * c.sp * c.t)
        val w = wMin + (wMax - wMin) * hash(i, 4)
        val ww = w * (0.6f + 0.9f * life)
        val x: Float
        val y: Float
        if (rise) {
            val base = if (cx >= 0f) cx + (hash(i, 1) - 0.5f) * 0.12f else 0.15f + 0.7f * hash(i, 1)
            x = base + sin(c.t * 0.5f + i * 1.3f) * 0.05f * (1f + life * 2f) + c.e.lean * 0.3f * life
            y = 1.1f - 1.25f * life
        } else {
            x = -0.2f + 1.4f * (if (side >= 0f) life else 1f - life)
            y = 0.2f + 0.6f * hash(i, 1) + sin(c.t * 0.6f + i) * 0.04f
        }
        val fade = sin(life * 3.1416f)
        c.add(SpriteKind.WISP, c.mx(x), c.my(y), ww, ww * 1.05f, life * 100f * (if (i % 2 == 0) 1f else -1f) + hash(i, 6) * 360f, fade * aScale, color)
    }
}

private fun smoke(c: C) {
    val g = c.g
    when (c.style) {
        1 -> wisps(c, 8 + (9 * g).toInt(), true, 0f, 0.25f, 0.7f, 0.3f + 0.5f * g, c.or(0xFF1A1A1A.toInt()), 0.1f)
        2 -> wisps(c, 8 + (9 * g).toInt(), true, 0f, 0.25f, 0.65f, 0.25f + 0.4f * g, c.or(0xFFF4F4F4.toInt()), 0.12f)
        3 -> {
            wisps(c, 8 + (8 * g).toInt(), false, 1f, 0.4f, 0.9f, 0.3f + 0.5f * g, c.or(0xFF3B3630.toInt()), 0.05f)
            fall(c, (4 + 14 * g).toInt(), SpriteKind.GLOW, 0.006f, 0.014f, 0.05f, 0.15f, 0.1f, 0.03f, 0f, 0.5f, 1f, { _ -> 0xFFFF8A1E.toInt() }, up = true)
        }
        4 -> wisps(c, 7 + (8 * g).toInt(), false, if (c.e.lean < 0f) -1f else 1f, 0.3f, 0.65f, 0.15f + 0.4f * g, c.col, 0.08f)
        5 -> wisps(c, 8 + (8 * g).toInt(), true, 0f, 0.08f, 0.2f, 0.2f + 0.3f * g, c.col, 0.12f, 0.5f)
        6 -> wisps(c, 9 + (8 * g).toInt(), true, 0f, 0.15f, 0.4f, 0.25f + 0.4f * g, c.col, 0.1f, 0.5f)
        7 -> {
            wisps(c, 7 + (8 * g).toInt(), true, 0f, 0.25f, 0.6f, 0.2f + 0.4f * g, c.col, 0.1f)
            fall(c, (8 + 30 * g).toInt(), SpriteKind.GLOW, 0.006f, 0.016f, 0.1f, 0.3f, 0.1f, 0.03f, 0f, 0.5f, 1f, { _ -> 0xFFFF9A2E.toInt() }, up = true)
        }
        else -> Unit
    }
}

private fun fogBanks(c: C, n: Int, yMin: Float, yMax: Float, wMin: Float, wMax: Float, aScale: Float, color: Int, rate: Float) {
    val dirBase = if (c.e.lean < 0f) -1f else 1f
    for (i in 0 until n) {
        val dir = if (i % 2 == 0) dirBase else -dirBase
        val x = fract(hash(i, 1) + 0.025f * c.sp * c.t * dir * rate)
        val w = wMin + (wMax - wMin) * hash(i, 3)
        c.add(SpriteKind.WISP, c.mx(x), c.my(yMin + (yMax - yMin) * hash(i, 2)), w, w * 0.4f, (hash(i, 7) - 0.5f) * 14f, aScale, color)
    }
}

private fun fog(c: C) {
    val g = c.g
    when (c.style) {
        1 -> {
            c.fill(0.1f + 0.2f * g, c.col)
            fogBanks(c, 10, 0.1f, 0.95f, 1.5f, 2.4f, 0.3f + 0.4f * g, c.col, 1f)
        }
        2 -> {
            c.fill(0.02f + 0.05f * g, c.col)
            fogBanks(c, 6, 0.2f, 0.9f, 1.0f, 1.6f, 0.1f + 0.15f * g, c.col, 1f)
        }
        3 -> fogBanks(c, 8, 0.72f, 1f, 1.4f, 2.2f, 0.25f + 0.4f * g, c.col, 0.8f)
        4 -> {
            val ramp = (c.lt / 4f).coerceIn(0f, 1f)
            c.fill((0.03f + 0.1f * g) * ramp, c.col)
            fogBanks(c, 9, 0.15f, 0.95f, 1.4f, 2.3f, (0.15f + 0.4f * g) * ramp, c.col, 2.2f - 1.2f * ramp)
        }
        5 -> {
            val gc = c.or(0xFF9FB59C.toInt())
            c.fill(0.04f + 0.1f * g, gc)
            fogBanks(c, 8, 0.3f, 0.95f, 1.3f, 2.2f, 0.2f + 0.35f * g, gc, 1f)
            c.vig(0.3f * g, 0xFF000A00.toInt())
        }
        else -> Unit
    }
}

private fun embers(c: C) {
    val g = c.g
    val orange = c.or(0xFFFF8A1E.toInt())
    when (c.style) {
        1 -> {
            val n = (15 + 80 * g).toInt()
            for (i in 0 until n) {
                val v = (0.15f + 0.3f * hash(i, 5)) * c.sp
                val life = fract(hash(i, 2) + v * c.t)
                val x = fract(hash(i, 1) + (life - 0.5f) * 0.2f * (hash(i, 3) - 0.5f) + c.e.lean * 0.15f * life)
                val flick = 0.5f + 0.5f * abs(sin(c.t * 18f + i * 2.3f))
                c.add(SpriteKind.GLOW, c.mx(x), c.my(1f - life), 0.01f + 0.02f * hash(i, 4), 0f, 0f, (1f - life) * flick, mixc(0xFFFFE08A.toInt(), orange, life))
            }
        }
        2 -> fall(c, (10 + 50 * g).toInt(), SpriteKind.GLOW, 0.012f, 0.03f, 0.04f, 0.1f, 0.12f, 0.05f, 0f, 0.4f, 0.9f, { _ -> orange }, up = true)
        3 -> {
            fall(c, (10 + 50 * g).toInt(), SpriteKind.PETAL, 0.01f, 0.025f, 0.03f, 0.08f, 0.1f, 0.05f, 0.6f, 0.4f, 0.85f, { _ -> 0xFF8A857E.toInt() }, flip = true, tall = 1.2f)
            fall(c, (8 + 30 * g).toInt(), SpriteKind.GLOW, 0.01f, 0.025f, 0.06f, 0.14f, 0.1f, 0.05f, 0f, 0.4f, 0.9f, { _ -> orange }, up = true)
        }
        else -> Unit
    }
}

private fun dust(c: C) {
    val g = c.g
    when (c.style) {
        1 -> {
            c.add(SpriteKind.STREAK, c.mx(0.75f), c.my(0.45f), 0.22f, 2.2f, -28f, 0.05f + 0.06f * g, 0xFFFFF2C8.toInt())
            val n = (20 + 90 * g).toInt()
            for (i in 0 until n) {
                val x = fract(hash(i, 1) + sin(c.t * 0.2f * c.sp + i) * 0.04f)
                val y = fract(hash(i, 2) - 0.015f * c.sp * c.t * (0.5f + hash(i, 5)))
                val a = 0.2f + 0.7f * (0.5f + 0.5f * sin(c.t * (0.8f + hash(i, 3)) + i * 3f))
                c.glow(c.mx(x), c.my(y), 0.005f + 0.011f * hash(i, 4), a, c.col)
            }
        }
        2 -> {
            val sand = c.or(0xFFC9A66B.toInt())
            c.fill(0.08f + 0.2f * g, sand)
            fall(c, (60 + 240 * g).toInt(), SpriteKind.DOT, 0.004f, 0.014f, 0.03f, 0.1f, 1.2f, 0.01f, 0f, 0.4f, 0.9f, { _ -> sand })
            fogBanks(c, 6, 0.2f, 0.95f, 1.3f, 2.0f, 0.12f + 0.2f * g, sand, 3f)
        }
        3 -> fogBanks(c, 6 + (4 * g).toInt(), 0.6f, 1f, 0.9f, 1.8f, 0.2f + 0.35f * g, c.or(0xFFB5A58A.toInt()), 1.6f)
        4 -> {
            val pollen = c.or(0xFFFFE66A.toInt())
            val n = (14 + 60 * g).toInt()
            for (i in 0 until n) {
                val x = fract(hash(i, 1) + 0.03f * sin(c.t * 0.3f + i) + 0.01f * c.t * c.sp + c.e.lean * 0.02f * c.t)
                val y = fract(hash(i, 2) + 0.02f * sin(c.t * 0.25f * c.sp + i * 1.7f) - 0.01f * c.t * c.sp)
                c.glow(c.mx(x), c.my(y), 0.008f + 0.016f * hash(i, 4), 0.35f + 0.5f * abs(sin(c.t * (0.7f + hash(i, 3)) + i)), pollen)
            }
        }
        5 -> fall(c, (15 + 90 * g).toInt(), SpriteKind.PETAL, 0.008f, 0.02f, 0.025f, 0.065f, 0.04f, 0.04f, 0.5f, 0.35f, 0.85f, { _ -> c.or(0xFFB5B0A8.toInt()) }, flip = true, tall = 1.2f)
        6 -> {
            c.fill(0.05f + 0.06f * g, 0xFFE0B060.toInt())
            c.vig(0.3f + 0.3f * g, 0xFF3A2A12.toInt())
            val n = (20 + 70 * g).toInt()
            for (i in 0 until n) {
                val x = fract(hash(i, 1) + sin(c.t * 0.2f + i) * 0.03f)
                val y = fract(hash(i, 2) - 0.012f * c.sp * c.t * (0.5f + hash(i, 5)))
                c.glow(c.mx(x), c.my(y), 0.004f + 0.01f * hash(i, 4), 0.25f + 0.5f * abs(sin(c.t * (0.6f + hash(i, 3)) + i)), c.or(0xFFFFE6B0.toInt()))
            }
        }
        else -> Unit
    }
}

private fun flock(c: C, kind: SpriteKind, n: Int, speed: Float, size: Float, flapRate: Float, color: Int) {
    val dirn = if (c.e.lean < 0f) -1f else 1f
    val lead = if (dirn > 0f) -0.15f + 1.3f * fract(c.t * 0.07f * c.sp * speed) else 1.15f - 1.3f * fract(c.t * 0.07f * c.sp * speed)
    for (i in 0 until n) {
        val x = lead + (hash(i, 1) - 0.5f) * 0.3f - 0.05f * hash(i, 7) * dirn
        val y = 0.28f + 0.08f * sin(c.t * 0.4f * c.sp) + (hash(i, 2) - 0.5f) * 0.16f + 0.012f * sin(c.t * 2.5f + i)
        val flap = 0.3f + 0.7f * abs(sin(c.t * (flapRate + 5f * hash(i, 3)) + i))
        val sz = size + 0.05f * hash(i, 4)
        c.add(kind, c.mx(x), c.my(y), sz, sz * 0.6f * flap, 0f, 0.95f, color)
    }
}

private fun flying(c: C) {
    val g = c.g
    when (c.style) {
        1 -> flock(c, SpriteKind.BAT, 3 + (10 * g).toInt(), 1.4f, 0.07f, 9f, c.or(0xFF111111.toInt()))
        2 -> {
            val n = 3 + (10 * g).toInt()
            for (i in 0 until n) {
                val x = fract(hash(i, 1) + 0.02f * c.sp * c.t * (0.5f + hash(i, 3)) + 0.05f * sin(c.t * 0.7f + i) + c.e.lean * 0.01f * c.t)
                val y = fract(hash(i, 2) + 0.03f * sin(c.t * 0.5f * c.sp + i * 2.1f) - 0.004f * c.t * c.sp)
                val flap = 0.25f + 0.75f * abs(sin(c.t * (5f + 4f * hash(i, 3)) + i))
                val sz = 0.04f + 0.03f * hash(i, 4)
                val colr = if (c.own) c.col else when (i % 3) { 0 -> 0xFFFF9A2E.toInt(); 1 -> 0xFF4DA3FF.toInt(); else -> 0xFFFFE23B.toInt() }
                c.add(SpriteKind.BUTTERFLY, c.mx(x), c.my(y), sz * flap, sz, sin(c.t * 0.8f + i) * 25f, 0.95f, colr)
            }
        }
        3 -> {
            val n = (20 + 60 * g).toInt()
            for (i in 0 until n) {
                val cx = hash(i, 1)
                val cy = hash(i, 2)
                val x = fract(cx + 0.05f * sin(c.t * (0.8f + hash(i, 3)) * c.sp + i) + 0.02f * sin(c.t * 3.1f + i * 2f))
                val y = fract(cy + 0.05f * cos(c.t * (0.7f + hash(i, 5)) * c.sp + i) + 0.02f * sin(c.t * 2.7f + i))
                val s = 0.012f + 0.01f * hash(i, 4)
                c.add(SpriteKind.BUG, c.mx(x), c.my(y), s, s, sin(c.t * 5f + i) * 30f, 0.85f, c.or(0xFF111111.toInt()))
            }
        }
        4 -> fall(c, (6 + 24 * g).toInt(), SpriteKind.SEED, 0.03f, 0.06f, 0.008f, 0.025f, 0.12f, 0.06f, 0.15f, 0.8f, 1f, { _ -> c.or(WHITE) }, up = true)
        5 -> fall(c, (5 + 22 * g).toInt(), SpriteKind.FEATHER, 0.03f, 0.065f, 0.03f, 0.07f, 0.05f, 0.07f, 0.4f, 0.85f, 1f, { _ -> c.or(WHITE) }, flip = true, tall = 1.6f)
        6 -> fall(c, (4 + 14 * g).toInt(), SpriteKind.PAPER, 0.04f, 0.08f, 0.04f, 0.1f, 0.35f, 0.06f, 0.8f, 0.9f, 1f, { _ -> c.or(0xFFF4F0E4.toInt()) }, flip = true)
        else -> Unit
    }
}

private fun bubbles(c: C) {
    val g = c.g
    when (c.style) {
        1 -> {
            c.fill(0.03f + 0.08f * g, 0xFF2A6FB0.toInt())
            fall(c, (10 + 36 * g).toInt(), SpriteKind.RING, 0.015f, 0.055f, 0.06f, 0.16f, 0f, 0.03f, 0f, 0.5f, 0.9f, { _ -> c.col }, up = true)
        }
        2 -> {
            val n = (20 + 90 * g).toInt()
            for (i in 0 until n) {
                val x = fract(hash(i, 1) + sin(c.t * (0.1f + 0.2f * hash(i, 3)) * c.sp + i) * 0.04f)
                val y = fract(hash(i, 2) + cos(c.t * (0.1f + 0.2f * hash(i, 5)) * c.sp + i) * 0.04f)
                c.glow(c.mx(x), c.my(y), 0.004f + 0.01f * hash(i, 4), 0.2f + 0.5f * abs(sin(c.t * 0.6f + i)), c.col)
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- light

private fun lensFlare(c: C, wide: Boolean) {
    val g = c.g
    val warm = c.or(0xFFFFE2A0.toInt())
    val pulse = 0.85f + 0.15f * sin(c.t * 1.3f * c.sp)
    val sx = c.mx(0.8f + 0.06f * sin(c.t * 0.4f * c.sp))
    val sy = c.my(0.2f)
    c.glow(sx, sy, 0.9f, (0.12f + 0.3f * g) * pulse, warm)
    c.glow(sx, sy, 0.22f, 0.6f * pulse, WHITE)
    if (wide) {
        c.add(SpriteKind.STREAK, sx, sy, 0.014f, 2.8f, 90f, (0.3f + 0.4f * g) * pulse, c.or(0xFF9FD0FF.toInt()))
        c.add(SpriteKind.STREAK, sx, sy, 0.004f, 2.8f, 90f, 0.8f * pulse, WHITE)
    } else {
        val ks = floatArrayOf(0.45f, 0.8f, 1.15f, 1.5f, 1.95f)
        val sizes = floatArrayOf(0.06f, 0.12f, 0.05f, 0.16f, 0.09f)
        for (j in ks.indices) {
            c.glow(sx + (c.mx(0.5f) - sx) * ks[j], sy + (c.my(0.5f) - sy) * ks[j], sizes[j], (0.08f + 0.18f * g) * pulse, if (j % 2 == 0) warm else RAINBOW[(j * 2) % 6])
        }
    }
}

private fun lights(c: C) {
    val g = c.g
    val t = c.t
    val period = 3.2f / (0.5f + c.e.speed * 2.5f)
    when (c.style) {
        0 -> c.fill(g * exp(-14f * (t % period)), c.or(WHITE))
        1 -> c.fill(g * exp(-6f * (t % period)), c.or(WHITE))
        2 -> c.fill(g * exp(-6f * (t % period)), c.or(BLACK))
        3 -> {
            val pulse = 0.5f + 0.5f * sin(t * 1.4f * c.sp)
            c.fill(g * (0.1f + 0.25f * pulse), c.or(0xFFFFF2D0.toInt()))
            c.glow(c.mx(0.5f), c.my(0.4f), 1.4f, g * 0.3f * pulse, c.or(0xFFFFE9A8.toInt()))
        }
        4 -> lensFlare(c, false)
        5 -> lensFlare(c, true)
        6 -> {
            val x = fract(t * 0.25f * c.sp) * 1.8f - 0.4f
            c.add(SpriteKind.STREAK, c.mx(x), c.my(0.5f), 0.22f, 2.4f, 20f, g * 0.3f, c.or(WHITE))
            c.add(SpriteKind.STREAK, c.mx(x), c.my(0.5f), 0.04f, 2.4f, 20f, g * 0.5f, c.or(WHITE))
        }
        7 -> {
            val n = 4 + (6 * g).toInt()
            val warm = c.or(0xFFFFE9A8.toInt())
            c.fill(0.03f + 0.05f * g, warm)
            for (i in 0 until n) {
                val phi = -8f + 62f * (i + 0.5f * hash(i, 3)) / n + 3f * sin(t * 0.3f * c.sp + i)
                val rad = phi * 0.017453f
                val len = 2.2f
                val su = c.mx(0.12f) * ASP
                val sv = c.my(-0.08f)
                val cu = su + sin(rad) * len / 2f
                val cv = sv + cos(rad) * len / 2f
                val a = (0.05f + 0.13f * g) * (0.6f + 0.4f * sin(t * 0.8f * c.sp + i * 2.1f))
                c.add(SpriteKind.STREAK, cu / ASP, cv, 0.07f + 0.12f * hash(i, 4), len, -phi, a, warm)
            }
        }
        8 -> {
            val per = 2.2f / c.sp
            val q = fract(t / per)
            val cx = c.mx(0.5f)
            val cy = c.my(0.5f)
            c.glow(cx, cy, 0.2f + 1.4f * q, g * 0.7f * (1f - q), c.or(WHITE))
            for (j in 0 until 18) {
                val ang = j * TAU / 18f + 0.2f * hash(j, 1)
                val r0 = 0.05f + 0.5f * q
                val r1 = r0 + 0.05f + 0.2f * (1f - q)
                c.seg(cx + cos(ang) * r0 / ASP, cy + sin(ang) * r0, cx + cos(ang) * r1 / ASP, cy + sin(ang) * r1, 0.006f, (1f - q) * 0.9f, c.or(WHITE))
            }
        }
        9 -> {
            for (k in 0 until 6) {
                val x = 0.5f + 0.45f * sin(t * 0.3f * c.sp + k * 1.1f)
                val y = 0.5f + 0.35f * cos(t * 0.25f * c.sp + k * 1.7f)
                c.glow(c.mx(x), c.my(y), 0.8f, g * 0.2f, if (c.own) c.col else RAINBOW[k])
            }
        }
        10 -> {
            val x = 0.3f + 0.2f * sin(t * 0.4f * c.sp)
            for (k in 0 until 6) c.add(SpriteKind.STREAK, c.mx(x + k * 0.03f), c.my(0.5f), 0.03f, 2.4f, 28f, 0.15f + 0.3f * g, if (c.own) c.col else RAINBOW[k])
        }
        11 -> {
            val pulse = 0.5f + 0.5f * sin(t * 2.2f * c.sp)
            c.vig(g * (0.2f + 0.5f * pulse), c.or(0xFFFFD27A.toInt()))
            c.glow(c.mx(0.5f), c.my(0.5f), 1.6f, g * 0.12f * pulse, c.or(0xFFFFD27A.toInt()))
        }
        12 -> {
            val nc = c.or(0xFFFF2DAA.toInt())
            val pulse = 0.8f + 0.2f * sin(t * 3f * c.sp)
            c.vig((0.35f + 0.55f * g) * pulse, nc)
            c.fill(0.04f * g, nc)
        }
        13 -> {
            val nc = c.or(0xFF5CC8FF.toInt())
            val step = floor(t * (10f + 10f * c.e.speed)).toInt()
            c.vig(g * (0.25f + 0.5f * hash(step, 1)), nc)
            for (i in 0 until 3) {
                if (hash(step, 10 + i) < 0.55f) {
                    val x0 = hash(step, 20 + i)
                    val y0 = hash(step, 30 + i)
                    c.seg(x0, y0, x0 + (hash(step, 40 + i) - 0.5f) * 0.2f, y0 + (hash(step, 50 + i) - 0.5f) * 0.2f, 0.004f, 0.9f, WHITE)
                }
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- glitch

private fun glitch(c: C) {
    val g = c.g
    val t = c.t
    val step = floor(t * (6f + 14f * c.e.speed)).toInt()
    val frame = floor(t * 24f).toInt()
    val cyan = 0xFF00E5FF.toInt()
    val red = 0xFFFF2020.toInt()
    val mag = 0xFFFF2DAA.toInt()
    when (c.style) {
        0 -> {
            val off = 0.004f + 0.012f * g * (0.5f + hash(step, 1))
            c.block(0.004f + off, 0.5f, 0.014f, 1.2f, 0.45f, c.or(red))
            c.block(0.996f - off, 0.5f, 0.014f, 1.2f, 0.45f, c.or(cyan))
            for (i in 0 until 3 + (3 * g).toInt()) {
                if (hash(step, 5 + i) < 0.7f) {
                    val y = hash(step, 15 + i)
                    val hgt = 0.01f + 0.03f * hash(step, 25 + i)
                    c.block(0.5f + (hash(step, 35 + i) - 0.5f) * 0.04f, y, 2.4f, hgt, 0.12f + 0.2f * g, if (i % 2 == 0) red else cyan)
                }
            }
        }
        1 -> {
            val pal = intArrayOf(WHITE, cyan, mag, BLACK)
            for (i in 0 until 2 + (8 * g).toInt()) {
                if (hash(step, i) < 0.7f) {
                    val cc = if (c.own) c.col else pal[(hash(step, 50 + i) * 4f).toInt().coerceIn(0, 3)]
                    c.block(hash(step, 10 + i), hash(step, 20 + i), 0.05f + 0.5f * hash(step, 30 + i), 0.01f + 0.06f * hash(step, 40 + i), 0.3f + 0.5f * hash(step, 60 + i), cc)
                }
            }
        }
        2 -> {
            for (i in 0 until 3 + (5 * g).toInt()) {
                if (hash(step, i) < 0.8f) c.block(0.5f, hash(step, 10 + i), 2.4f, 0.004f + 0.006f * hash(step, 20 + i), 0.2f + 0.3f * hash(step, 30 + i), c.or(WHITE))
            }
            c.block(0.5f, fract(t * 0.15f * c.sp) * 1.2f - 0.1f, 2.4f, 0.05f, 0.08f + 0.08f * g, c.or(WHITE))
            c.fill(0.04f + 0.05f * g, 0xFF2A4BFF.toInt())
            for (k in 0 until 18) c.block(hash(frame + k, 1), 0.965f, 0.05f + 0.1f * hash(frame + k, 2), 0.006f, 0.5f, c.or(WHITE))
        }
        3 -> {
            val n = (120 + 280 * g).toInt()
            for (i in 0 until n) {
                val k = i + frame * 131
                val gr = (hash(k, 4) * 255f).toInt()
                val cc = if (c.own) c.col else (0xFF shl 24) or (gr shl 16) or (gr shl 8) or gr
                val s = 0.004f + 0.01f * hash(k, 3)
                c.block(hash(k, 1), hash(k, 2), s, s, 0.4f + 0.45f * g, cc)
            }
        }
        4 -> {
            for (i in 0 until 2 + (5 * g).toInt()) {
                if (hash(step, i) < 0.8f) c.block(0.5f, hash(step, 10 + i), 2.4f, 0.02f + 0.08f * hash(step, 20 + i), 0.12f + 0.25f * hash(step, 30 + i), if (i % 2 == 0) c.or(WHITE) else BLACK)
            }
            c.fill(0.06f * g * hash(frame, 3), BLACK)
        }
        5 -> {
            for (i in 0 until 1 + (2 * g).toInt()) {
                if (hash(step, i) < 0.75f) {
                    val y = hash(step, 10 + i)
                    c.block(0.5f, y, 2.4f, 0.004f, 0.9f, c.or(WHITE))
                    c.block(0.5f, y + 0.03f, 2.4f, 0.05f, 0.12f, c.or(WHITE))
                    c.block(0.5f + 0.02f, y + 0.07f, 2.4f, 0.003f, 0.6f, c.or(cyan))
                }
            }
        }
        6 -> {
            val cols = 16
            val rows = 9
            for (cy in 0 until rows) {
                for (cx in 0 until cols) {
                    val cell = cy * cols + cx
                    if (hash(step * 7 + cell, 2) < 0.04f + 0.2f * g) {
                        val cc = if (c.own) c.col else RAINBOW[(hash(step * 7 + cell, 5) * 6f).toInt().coerceIn(0, 5)]
                        c.block((cx + 0.5f) / cols, (cy + 0.5f) / rows, ASP / cols, 1f / rows, 0.3f + 0.2f * g, cc)
                    }
                }
            }
        }
        7 -> {
            for (i in 0 until 72) c.block(0.5f, (i + 0.5f) / 72f, 2.4f, 0.0035f, 0.1f + 0.22f * g, c.or(BLACK))
            c.block(0.5f, fract(t * 0.1f * c.sp), 2.4f, 0.08f, 0.05f + 0.06f * g, WHITE)
        }
        8 -> {
            val slow = floor(t * 2f).toInt()
            for (i in 0 until 2 + (5 * g).toInt()) {
                val cc = if (c.own) c.col else mixc(RAINBOW[(hash(slow, i) * 6f).toInt().coerceIn(0, 5)], WHITE, 0.4f)
                c.block(hash(slow, 10 + i), hash(slow, 20 + i), 0.3f + 0.8f * hash(slow, 30 + i), 0.05f + 0.2f * hash(slow, 40 + i), 0.18f + 0.22f * hash(slow, 50 + i), cc)
            }
            for (i in 0 until 3) c.block(0.5f, hash(step, 70 + i), 2.4f, 0.01f, 0.2f, c.or(WHITE))
        }
        9 -> {
            val pts = 48
            for (k in 0 until pts) {
                val u0 = k / pts.toFloat()
                val u1 = (k + 1) / pts.toFloat()
                val y0 = 0.5f + 0.12f * g * sin(u0 * TAU * 2f + t * 3f * c.sp) + 0.04f * sin(u0 * TAU * 7f - t * 5f)
                val y1 = 0.5f + 0.12f * g * sin(u1 * TAU * 2f + t * 3f * c.sp) + 0.04f * sin(u1 * TAU * 7f - t * 5f)
                c.seg(c.mx(u0), c.my(y0), c.mx(u1), c.my(y1), 0.006f, 0.9f, c.or(cyan))
                c.seg(c.mx(u0), c.my(y0 + 0.012f), c.mx(u1), c.my(y1 + 0.012f), 0.005f, 0.5f, mag)
            }
        }
        10 -> {
            c.glow(c.mx(-0.05f), c.my(0.5f), 1.5f, 0.15f + 0.3f * g, red)
            c.glow(c.mx(1.05f), c.my(0.5f), 1.5f, 0.15f + 0.3f * g, cyan)
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- film

private fun grain(c: C, n: Int, a: Float) {
    val frame = floor(c.t * 18f).toInt()
    for (i in 0 until n) {
        val k = i + frame * 131
        c.add(SpriteKind.DOT, c.mx(hash(k, 1)), c.my(hash(k, 2)), 0.003f + 0.003f * hash(k, 3), 0f, 0f, a, if (i % 2 == 0) WHITE else BLACK)
    }
}

private fun scratches(c: C, a: Float) {
    val step = floor(c.t * 10f).toInt()
    if (hash(step, 7) < 0.5f) c.add(SpriteKind.STREAK, c.mx(hash(step, 9)), c.e.y, 0.0025f, c.e.h, 0f, a, WHITE)
    if (hash(step, 8) < 0.2f) c.add(SpriteKind.STREAK, c.mx(hash(step, 10)), c.e.y, 0.002f, c.e.h, 0f, a, WHITE)
}

private fun specks(c: C, n: Int, a: Float) {
    val step = floor(c.t * 8f).toInt()
    for (i in 0 until n) {
        val k = step * 11 + i
        if (hash(k, 1) < 0.5f) c.add(SpriteKind.DOT, c.mx(hash(k, 2)), c.my(hash(k, 3)), 0.004f + 0.01f * hash(k, 4), 0f, 0f, a, if (i % 3 == 0) WHITE else BLACK)
    }
}

private fun scan(c: C, n: Int, a: Float) {
    for (i in 0 until n) c.block(0.5f, (i + 0.5f) / n, 2.4f, 0.0035f, a, BLACK)
}

private fun flicker(c: C, a: Float) {
    c.fill((0.03f + 0.1f * hash(floor(c.t * 20f).toInt(), 11)) * a, BLACK)
}

private fun filmfx(c: C) {
    val g = c.g
    val sepia = c.or(0xFF8C5A2B.toInt())
    when (c.style) {
        0 -> grain(c, (80 + 250 * g).toInt(), 0.16f + 0.16f * g)
        1 -> {
            scratches(c, 0.55f)
            if (hash(floor(c.t * 10f).toInt(), 12) < 0.4f * g) c.add(SpriteKind.STREAK, c.mx(hash(floor(c.t * 10f).toInt(), 13)), c.e.y, 0.002f, c.e.h, 0f, 0.4f, WHITE)
            specks(c, 6, 0.5f)
        }
        2 -> specks(c, (14 + 30 * g).toInt(), 0.75f)
        3 -> {
            flicker(c, g * 2f)
            if (hash(floor(c.t * 14f).toInt(), 12) > 0.9f) c.fill(0.06f * g, WHITE)
        }
        4 -> {
            c.fill(0.1f + 0.15f * g, c.or(0xFFFFA040.toInt()))
            c.vig(0.45f, 0xFF301800.toInt())
            grain(c, (60 + 120 * g).toInt(), 0.2f)
            flicker(c, g * 2f)
            scratches(c, 0.5f)
            specks(c, 10, 0.6f)
        }
        5 -> {
            c.fill(0.05f, c.or(0xFFFFE0B0.toInt()))
            c.vig(0.3f, BLACK)
            grain(c, (100 + 200 * g).toInt(), 0.24f)
            specks(c, 14, 0.6f)
            scratches(c, 0.4f)
        }
        6 -> {
            c.fill(0.04f, c.or(0xFFFFD8A0.toInt()))
            c.vig(0.25f + 0.2f * g, BLACK)
            grain(c, (40 + 80 * g).toInt(), 0.12f)
        }
        7 -> {
            c.fill(0.05f + 0.05f * g, c.or(0xFF3050B0.toInt()))
            scan(c, 36, 0.08f + 0.1f * g)
            val step = floor(c.t * 8f).toInt()
            c.block(0.5f, fract(c.t * 0.12f * c.sp) * 1.2f - 0.1f, 2.4f, 0.05f, 0.08f, WHITE)
            for (k in 0 until 16) c.block(hash(step + k, 1), 0.965f, 0.05f + 0.12f * hash(step + k, 2), 0.006f, 0.5f, WHITE)
            c.vig(0.3f, BLACK)
        }
        8 -> {
            scan(c, 72, 0.1f + 0.2f * g)
            c.vig(0.5f + 0.3f * g, BLACK)
            c.fill(0.05f, c.or(0xFF30A050.toInt()))
            flicker(c, g * 2f)
        }
        9 -> {
            c.fill(0.25f + 0.35f * g, sepia)
            c.vig(0.35f + 0.4f * g, 0xFF2B1A0A.toInt())
            specks(c, 16, 0.6f)
            scratches(c, 0.5f)
        }
        10 -> {
            c.fill(0.2f + 0.25f * g, sepia)
            grain(c, (100 + 200 * g).toInt(), 0.22f)
            specks(c, 24, 0.65f)
            scratches(c, 0.55f)
            c.vig(0.3f + 0.3f * g, 0xFF2B1A0A.toInt())
            flicker(c, g * 2f)
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- colour looks and textures

private fun blotches(c: C, n: Int, aMin: Float, aMax: Float, sMin: Float, sMax: Float, color: Int, seed: Int) {
    for (i in 0 until n) {
        val k = i + seed
        c.dot(c.mx(hash(k, 1)), c.my(hash(k, 2)), sMin + (sMax - sMin) * hash(k, 3), aMin + (aMax - aMin) * hash(k, 4), color)
    }
}

private fun grade(c: C) {
    val g = c.g
    val t = c.t
    when (c.style) {
        0 -> { c.fill(0.08f + 0.22f * g, c.or(0xFFFFA040.toInt())); c.vig(0.15f * g, 0xFF301800.toInt()) }
        1 -> c.fill(0.08f + 0.22f * g, c.or(0xFF5BA3FF.toInt()))
        2 -> {
            c.fill(0.1f + 0.2f * g, c.or(0xFFFFB347.toInt()))
            c.glow(c.mx(0.88f), c.my(0.1f), 1.3f, 0.12f + 0.2f * g, 0xFFFFD27A.toInt())
            c.vig(0.2f + 0.2f * g, 0xFF3A1A00.toInt())
        }
        3 -> { c.fill(0.12f + 0.25f * g, c.or(0xFF2A4B9B.toInt())); c.vig(0.3f + 0.3f * g, 0xFF000820.toInt()) }
        4 -> {
            c.dot(c.mx(0.05f), c.my(0.9f), 1.8f, 0.14f + 0.25f * g, 0xFF1FA6B0.toInt())
            c.dot(c.mx(0.95f), c.my(0.1f), 1.8f, 0.12f + 0.22f * g, 0xFFFF8A2E.toInt())
            c.vig(0.12f * g, BLACK)
        }
        5 -> {
            c.fill(0.3f + 0.35f * g, c.or(0xFF21FF5A.toInt()))
            scan(c, 60, 0.12f)
            c.vig(0.5f, 0xFF001000.toInt())
            grain(c, 60, 0.18f)
        }
        6 -> c.fill(0.4f + 0.35f * g, c.or(0xFF8A8A8A.toInt()))
        7 -> { c.fill(0.1f + 0.12f * g, c.or(0xFF1B2A3C.toInt())); c.vig(0.25f + 0.3f * g, BLACK) }
        8 -> { c.vig(0.45f + 0.4f * g, BLACK); c.fill(0.08f + 0.1f * g, BLACK) }
        9 -> {
            c.fill(0.15f + 0.2f * g, c.or(0xFF2B3BFF.toInt()))
            c.dot(c.mx(0.9f), c.my(0.15f), 1.8f, 0.18f + 0.25f * g, 0xFFFF4FA8.toInt())
        }
        10 -> {
            c.fill(0.1f + 0.2f * g, c.or(0xFFFF6A3D.toInt()))
            c.dot(c.mx(0.5f), c.my(1f), 2.2f, 0.2f + 0.3f * g, 0xFFFF9A3D.toInt())
            c.vig(0.2f + 0.25f * g, 0xFF40104A.toInt())
        }
        11 -> {
            c.fill(0.1f + 0.2f * g, c.or(0xFF7FA6FF.toInt()))
            c.vig(0.35f + 0.35f * g, 0xFF000820.toInt())
            c.glow(c.mx(0.85f), c.my(0.12f), 0.5f, 0.35f, 0xFFEAF2FF.toInt())
        }
        12 -> {
            c.fill(0.15f + 0.25f * g, c.or(0xFF4E7A4A.toInt()))
            c.vig(0.45f + 0.4f * g, BLACK)
            if (hash(floor(t * 12f).toInt(), 4) < 0.2f) c.fill(0.25f * g, BLACK)
        }
        13 -> {
            c.fill(0.05f + 0.12f * g * (0.7f + 0.3f * sin(t * 0.8f * c.sp)), c.or(WHITE))
            for (k in 0 until 5) c.glow(c.mx(0.5f + 0.4f * sin(t * 0.2f * c.sp + k * 1.3f)), c.my(0.5f + 0.35f * cos(t * 0.17f * c.sp + k * 2.1f)), 0.7f, 0.1f * g + 0.04f, if (c.own) c.col else mixc(RAINBOW[k], WHITE, 0.5f))
        }
        else -> Unit
    }
}

private fun texture(c: C) {
    val g = c.g
    when (c.style) {
        0 -> {
            c.fill(0.18f + 0.2f * g, c.or(0xFFF1E6C8.toInt()))
            blotches(c, 30, 0.03f, 0.08f, 0.1f, 0.4f, 0xFFB8A070.toInt(), 0)
            blotches(c, 60, 0.1f, 0.3f, 0.003f, 0.008f, 0xFF6B5A3A.toInt(), 100)
        }
        1 -> {
            c.fill(0.28f + 0.3f * g, c.or(0xFFD9B77A.toInt()))
            c.vig(0.4f + 0.4f * g, 0xFF5A3A12.toInt())
            blotches(c, 24, 0.05f, 0.12f, 0.15f, 0.5f, 0xFF8A5A1E.toInt(), 200)
            blotches(c, 50, 0.1f, 0.3f, 0.003f, 0.008f, 0xFF4A3410.toInt(), 300)
        }
        2 -> {
            c.fill(0.08f, BLACK)
            blotches(c, 40, 0.08f, 0.25f, 0.1f, 0.5f, BLACK, 400)
            blotches(c, 60, 0.1f, 0.35f, 0.003f, 0.01f, WHITE, 500)
        }
        3 -> {
            for (i in 0 until 14 + (30 * g).toInt()) {
                val x0 = hash(i, 1)
                val y0 = hash(i, 2)
                val ang = hash(i, 3) * TAU
                val len = 0.04f + 0.25f * hash(i, 4)
                c.seg(x0, y0, x0 + cos(ang) * len / ASP, y0 + sin(ang) * len, 0.0018f, 0.18f + 0.3f * hash(i, 5), if (i % 3 == 0) BLACK else WHITE)
            }
        }
        4 -> {
            c.fill(0.1f, c.or(0xFF7A3A18.toInt()))
            blotches(c, 36, 0.1f, 0.3f, 0.1f, 0.45f, 0xFFB5501F.toInt(), 600)
            blotches(c, 20, 0.1f, 0.25f, 0.06f, 0.3f, 0xFF5A2A10.toInt(), 700)
        }
        5 -> {
            c.fill(0.12f + 0.1f * g, c.or(0xFF8C8C88.toInt()))
            blotches(c, 40, 0.06f, 0.18f, 0.1f, 0.4f, 0xFF6A6A66.toInt(), 800)
            blotches(c, 24, 0.05f, 0.14f, 0.1f, 0.4f, WHITE, 900)
            blotches(c, 50, 0.1f, 0.3f, 0.003f, 0.008f, 0xFF3A3A38.toInt(), 1000)
        }
        6 -> {
            for (k in 0 until 3 + (3 * g).toInt()) {
                var x = 0.15f + 0.7f * hash(k, 1)
                var y = 0.1f + 0.8f * hash(k, 2)
                var ang = hash(k, 3) * TAU
                for (s in 0 until 12) {
                    ang += (hash(k * 20 + s, 4) - 0.5f) * 1.1f
                    val len = 0.03f + 0.04f * hash(k * 20 + s, 5)
                    val nx = x + cos(ang) * len / ASP
                    val ny = y + sin(ang) * len
                    c.seg(x, y, nx, ny, 0.003f * (1.4f - s / 14f), 0.85f, 0xFF101010.toInt())
                    c.seg(x + 0.001f, y + 0.001f, nx + 0.001f, ny + 0.001f, 0.0012f, 0.3f, WHITE)
                    x = nx
                    y = ny
                }
            }
        }
        7 -> {
            c.fill(0.06f + 0.1f * g, c.or(0xFFDDF0FF.toInt()))
            c.vig(0.35f + 0.45f * g, c.or(WHITE))
            blotches(c, 30, 0.05f, 0.18f, 0.08f, 0.35f, WHITE, 1100)
            for (i in 0 until 10) c.glow(c.mx(hash(i, 1)), c.my(hash(i, 2)), 0.01f + 0.02f * hash(i, 3), 0.3f + 0.5f * abs(sin(c.t * 1.2f + i)), WHITE)
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- frames

private fun frames(c: C) {
    val g = c.g
    val t = c.t
    when (c.style) {
        0 -> {
            val h = 0.05f + 0.07f * g
            c.block(0.5f, h / 2f, 2.4f, h, 1f, c.or(BLACK))
            c.block(0.5f, 1f - h / 2f, 2.4f, h, 1f, c.or(BLACK))
        }
        1 -> {
            val th = 0.008f + 0.02f * g
            c.block(th / 2f / ASP, 0.5f, th, 1.2f, 1f, c.or(WHITE))
            c.block(1f - th / 2f / ASP, 0.5f, th, 1.2f, 1f, c.or(WHITE))
            c.block(0.5f, th / 2f, 2.4f, th, 1f, c.or(WHITE))
            c.block(0.5f, 1f - th / 2f, 2.4f, th, 1f, c.or(WHITE))
        }
        2 -> {
            val s = 0.035f + 0.02f * g
            val b = 0.14f + 0.06f * g
            val cc = c.or(0xFFF8F6F0.toInt())
            c.block(s / 2f / ASP, 0.5f, s, 1.2f, 1f, cc)
            c.block(1f - s / 2f / ASP, 0.5f, s, 1.2f, 1f, cc)
            c.block(0.5f, s / 2f, 2.4f, s, 1f, cc)
            c.block(0.5f, 1f - b / 2f, 2.4f, b, 1f, cc)
        }
        3 -> {
            val s = 0.05f + 0.03f * g
            val cc = c.or(0xFFF3E3C3.toInt())
            val brown = 0xFF6B4A22.toInt()
            c.block(s / 2f / ASP, 0.5f, s, 1.2f, 1f, cc)
            c.block(1f - s / 2f / ASP, 0.5f, s, 1.2f, 1f, cc)
            c.block(0.5f, s / 2f, 2.4f, s, 1f, cc)
            c.block(0.5f, 1f - s / 2f, 2.4f, s, 1f, cc)
            c.block(s / ASP, 0.5f, 0.004f, 1f - 2f * s, 0.8f, brown)
            c.block(1f - s / ASP, 0.5f, 0.004f, 1f - 2f * s, 0.8f, brown)
            c.block(0.5f, s, ASP - 2f * s, 0.004f, 0.8f, brown)
            c.block(0.5f, 1f - s, ASP - 2f * s, 0.004f, 0.8f, brown)
            c.vig(0.3f, 0xFF2B1A0A.toInt())
        }
        4 -> {
            val w = 0.07f + 0.02f * g
            c.block(w / 2f / ASP, 0.5f, w, 1.2f, 0.95f, BLACK)
            c.block(1f - w / 2f / ASP, 0.5f, w, 1.2f, 0.95f, BLACK)
            for (i in 0 until 10) {
                val y = fract(i / 10f + t * 0.1f * c.sp)
                c.block(w / 2f / ASP, y, w * 0.45f, 0.04f, 0.95f, c.or(WHITE))
                c.block(1f - w / 2f / ASP, y, w * 0.45f, 0.04f, 0.95f, c.or(WHITE))
            }
        }
        5 -> {
            val l = 0.04f
            val r = 0.96f
            val tp = 0.06f
            val bt = 0.94f
            val arm = 0.12f
            val th = 0.006f
            for (sx in 0..1) {
                val cx = if (sx == 0) l else r
                val dx = if (sx == 0) 1f else -1f
                for (sy in 0..1) {
                    val cy = if (sy == 0) tp else bt
                    val dy = if (sy == 0) 1f else -1f
                    c.block(cx + dx * arm / 2f / ASP, cy, arm, th, 0.9f, c.or(WHITE))
                    c.block(cx, cy + dy * arm / 2f, th, arm, 0.9f, c.or(WHITE))
                }
            }
            c.dot(l + 0.045f, tp + 0.07f, 0.035f, if ((t * 1.2f).toInt() % 2 == 0) 1f else 0.1f, 0xFFE02020.toInt())
            c.block(0.5f, 0.5f, 0.05f, th * 0.7f, 0.7f, c.or(WHITE))
            c.block(0.5f, 0.5f, th * 0.7f, 0.05f, 0.7f, c.or(WHITE))
        }
        6 -> c.block(0.5f, 0.5f, 0.012f + 0.01f * g, 1.2f, 0.95f, c.or(WHITE))
        7 -> {
            val th = 0.006f + 0.01f * g
            val e = c.e
            val cc = c.or(WHITE)
            c.block(e.x - e.w / 2f, e.y, th, e.h, 0.95f, cc)
            c.block(e.x + e.w / 2f, e.y, th, e.h, 0.95f, cc)
            c.block(e.x, e.y - e.h / 2f, e.w * ASP + th, th, 0.95f, cc)
            c.block(e.x, e.y + e.h / 2f, e.w * ASP + th, th, 0.95f, cc)
        }
        8 -> c.vig(0.5f + 0.5f * g, c.or(BLACK))
        else -> Unit
    }
}

// ---------------------------------------------------------------- HUD and tech

private fun ecgWave(p: Float): Float = when {
    p < 0.10f -> 0f
    p < 0.16f -> 0.15f * sin((p - 0.10f) / 0.06f * 3.1416f)
    p < 0.22f -> 0f
    p < 0.25f -> -0.12f * ((p - 0.22f) / 0.03f)
    p < 0.29f -> -0.12f + 1.12f * ((p - 0.25f) / 0.04f)
    p < 0.33f -> 1f - 1.35f * ((p - 0.29f) / 0.04f)
    p < 0.37f -> -0.35f + 0.35f * ((p - 0.33f) / 0.04f)
    p < 0.50f -> 0f
    p < 0.62f -> 0.25f * sin((p - 0.50f) / 0.12f * 3.1416f)
    else -> 0f
}

private fun gridLines(c: C, nx: Int, ny: Int, a: Float, color: Int) {
    for (i in 0..nx) c.block(i / nx.toFloat(), 0.5f, 0.002f, 1.2f, a, color)
    for (i in 0..ny) c.block(0.5f, i / ny.toFloat(), 2.4f, 0.002f, a, color)
}

private fun hud(c: C) {
    val g = c.g
    val t = c.t
    val e = c.e
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    when (c.style) {
        0 -> {
            val r = (0.08f + 0.05f * g) * (1f + 0.06f * sin(t * 3f * c.sp))
            val th = 0.0035f
            c.add(SpriteKind.RING, cx, cy, 2f * r, 2f * r, 0f, 0.9f, c.col)
            c.add(SpriteKind.RING, cx, cy, 0.7f * r, 0.7f * r, 0f, 0.6f, c.col)
            c.block(cx, cy - r * 1.25f, th, r * 0.7f, 0.9f, c.col)
            c.block(cx, cy + r * 1.25f, th, r * 0.7f, 0.9f, c.col)
            c.block(cx - r * 1.25f / ASP, cy, r * 0.7f, th, 0.9f, c.col)
            c.block(cx + r * 1.25f / ASP, cy, r * 0.7f, th, 0.9f, c.col)
            c.dot(cx, cy, 0.008f, 1f, c.col)
        }
        1 -> {
            val ph = t % 2.5f
            val sc = 1f + 1.2f * exp(-4f * ph)
            val hw = e.w * 0.4f * sc
            val hh = e.h * 0.4f * sc
            val arm = 0.06f
            val th = 0.005f
            val cc = if (ph > 0.6f && !c.own) 0xFFFF3030.toInt() else c.col
            for (sx in 0..1) {
                val dx = if (sx == 0) -1f else 1f
                for (sy in 0..1) {
                    val dy = if (sy == 0) -1f else 1f
                    val x = e.x + dx * hw
                    val y = e.y + dy * hh
                    c.block(x - dx * arm / 2f / ASP, y, arm, th, 0.95f, cc)
                    c.block(x, y - dy * arm / 2f, th, arm, 0.95f, cc)
                }
            }
            if (ph > 0.6f) c.dot(e.x, e.y, 0.012f, if ((t * 4f).toInt() % 2 == 0) 1f else 0.2f, cc)
        }
        2 -> {
            val r = 0.45f * min(e.h, e.w * ASP)
            c.add(SpriteKind.RING, cx, cy, 2f * r, 2f * r, 0f, 0.6f, c.col)
            c.add(SpriteKind.RING, cx, cy, 1.33f * r, 1.33f * r, 0f, 0.35f, c.col)
            c.add(SpriteKind.RING, cx, cy, 0.66f * r, 0.66f * r, 0f, 0.35f, c.col)
            c.block(cx, cy, 0.0025f, 2f * r, 0.35f, c.col)
            c.block(cx, cy, 2f * r, 0.0025f, 0.35f, c.col)
            val ang = t * 1.6f * c.sp
            for (k in 0 until 14) {
                val a = ang - k * 0.05f
                c.seg(cx, cy, cx + cos(a) * r / ASP, cy + sin(a) * r, 0.006f * (1f - k / 14f), (1f - k / 14f) * 0.8f, c.col)
            }
            for (i in 0 until 5) {
                val rr = r * (0.3f + 0.6f * hash(i, 1))
                val th = hash(i, 2) * TAU
                val d = (((ang - th) % TAU) + TAU) % TAU
                c.dot(cx + cos(th) * rr / ASP, cy + sin(th) * rr, 0.02f, exp(-d * 1.2f), mixc(c.col, WHITE, 0.5f))
            }
        }
        3 -> {
            val r = 0.45f * min(e.h, e.w * ASP)
            val cc = c.or(0xFF3DF5A0.toInt())
            for (k in 0 until 3) {
                val ph = fract(t * 0.4f * c.sp + k / 3f)
                c.add(SpriteKind.RING, cx, cy, 2f * r * ph, 2f * r * ph, 0f, (1f - ph) * 0.8f, cc)
            }
            c.dot(cx, cy, 0.015f, 1f, cc)
        }
        4 -> {
            gridLines(c, 12, 8, 0.2f + 0.2f * g, c.col)
            c.block(cx, cy, 0.05f, 0.004f, 0.9f, c.col)
            c.block(cx, cy, 0.004f, 0.05f, 0.9f, c.col)
        }
        5 -> {
            c.fill(0.45f + 0.3f * g, c.or(0xFF1B4F9C.toInt()))
            gridLines(c, 16, 9, 0.28f, WHITE)
            c.block(0.5f, 0.03f, 2.4f, 0.006f, 0.7f, WHITE)
            c.block(0.5f, 0.97f, 2.4f, 0.006f, 0.7f, WHITE)
        }
        6 -> {
            val green = c.or(0xFF22E04A.toInt())
            val cols = 26
            for (i in 0 until cols) {
                val x = (i + 0.5f) / cols
                val v = (0.15f + 0.35f * hash(i, 5)) * c.sp
                val head = fract(hash(i, 2) + v * t) * 1.3f
                for (k in 0 until 8) {
                    val y = head - k * 0.035f
                    if (y < -0.05f || y > 1.05f) continue
                    c.block(c.mx(x), c.my(y), 0.009f, 0.026f, (1f - k / 8f) * 0.9f, if (k == 0) mixc(green, WHITE, 0.7f) else green)
                }
            }
        }
        7 -> {
            val y = fract(t * 0.3f * c.sp)
            c.add(SpriteKind.STREAK, 0.5f, c.my(y), 0.06f, 2.4f, 90f, 0.15f + 0.2f * g, c.col)
            c.block(0.5f, c.my(y), 2.4f, 0.004f, 0.95f, c.col)
        }
        8 -> {
            val barW = 1.0f
            val barH = 0.022f
            val y = c.my(0.9f)
            val p = fract(t * 0.25f * c.sp)
            val left = 0.5f - barW / 2f / ASP
            c.block(0.5f, y, barW + 0.01f, barH + 0.008f, 0.5f, BLACK)
            c.block(left + p * barW / 2f / ASP, y, p * barW, barH, 0.95f, c.col)
        }
        9 -> {
            val green = c.or(0xFF3DF58A.toInt())
            val n = 70
            for (k in 0 until n) {
                val u0 = k / n.toFloat()
                val u1 = (k + 1) / n.toFloat()
                val y0 = 0.5f - 0.2f * (0.4f + 0.6f * g) * ecgWave(fract(u0 * 2.2f - t * 0.5f * c.sp))
                val y1 = 0.5f - 0.2f * (0.4f + 0.6f * g) * ecgWave(fract(u1 * 2.2f - t * 0.5f * c.sp))
                c.seg(c.mx(u0), c.my(y0), c.mx(u1), c.my(y1), 0.006f, 0.3f + 0.7f * u0, green)
            }
        }
        10 -> {
            c.fill(0.08f, 0xFF6A7A6A.toInt())
            scan(c, 48, 0.06f)
            c.vig(0.4f, BLACK)
            val arm = 0.07f
            for (sx in 0..1) {
                val x = if (sx == 0) 0.05f else 0.95f
                val dx = if (sx == 0) 1f else -1f
                for (sy in 0..1) {
                    val y = if (sy == 0) 0.07f else 0.93f
                    val dy = if (sy == 0) 1f else -1f
                    c.block(x + dx * arm / 2f / ASP, y, arm, 0.004f, 0.8f, WHITE)
                    c.block(x, y + dy * arm / 2f, 0.004f, arm, 0.8f, WHITE)
                }
            }
            c.dot(0.09f, 0.12f, 0.03f, if ((t * 1.2f).toInt() % 2 == 0) 1f else 0.1f, 0xFFE02020.toInt())
        }
        11 -> {
            val n = 12
            val xs = FloatArray(n)
            val ys = FloatArray(n)
            for (i in 0 until n) {
                xs[i] = c.mx(0.5f + 0.42f * sin(t * 0.2f * c.sp * (0.5f + hash(i, 3)) + i * 1.7f))
                ys[i] = c.my(0.5f + 0.4f * cos(t * 0.17f * c.sp * (0.5f + hash(i, 4)) + i * 2.3f))
            }
            for (i in 0 until n) {
                for (j in i + 1 until n) {
                    val du = (xs[i] - xs[j]) * ASP
                    val dv = ys[i] - ys[j]
                    val d = sqrt(du * du + dv * dv)
                    if (d < 0.32f) c.seg(xs[i], ys[i], xs[j], ys[j], 0.002f, (1f - d / 0.32f) * 0.7f, c.col)
                }
            }
            for (i in 0 until n) c.glow(xs[i], ys[i], 0.03f + 0.012f * hash(i, 5), 0.9f, c.col)
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- energy and magic

private fun energy(c: C) {
    val g = c.g
    val t = c.t
    val e = c.e
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    val r0 = 0.38f * min(e.h, e.w * ASP)
    when (c.style) {
        0 -> {
            val pulse = 0.7f + 0.3f * sin(t * 2f * c.sp)
            c.vig((0.3f + 0.5f * g) * pulse, c.col)
            c.glow(cx, cy, 1.8f, 0.1f * g * pulse, c.col)
            fall(c, (8 + 30 * g).toInt(), SpriteKind.GLOW, 0.01f, 0.03f, 0.1f, 0.3f, 0f, 0.03f, 0f, 0.4f, 0.9f, { _ -> c.col }, up = true)
        }
        1 -> {
            val per = 1.8f / c.sp
            val q = fract(t / per)
            val q2 = fract(t / per - 0.12f)
            val s = 0.1f + 1.5f * q
            val s2 = 0.1f + 1.5f * q2
            c.add(SpriteKind.RING, cx, cy, s, s, 0f, (1f - q) * 0.9f, c.col)
            c.add(SpriteKind.RING, cx, cy, s2, s2, 0f, (1f - q2) * 0.5f, c.col)
            if (q < 0.1f) c.glow(cx, cy, 0.4f, 0.8f * (1f - q * 10f), WHITE)
        }
        2 -> {
            val per = 1.6f / c.sp
            for (k in 0 until 3) {
                val q = fract(t / per - k * 0.15f)
                val s = 0.05f + 0.7f * q
                c.add(SpriteKind.RING, cx, cy, s, s * 0.5f, 0f, (1f - q) * 0.8f, c.col)
            }
            val q = fract(t / per)
            for (j in 0 until 12) {
                val ang = j * TAU / 12f
                c.seg(cx + cos(ang) * q * 0.15f / ASP, cy + sin(ang) * q * 0.15f, cx + cos(ang) * (q * 0.15f + 0.05f) / ASP, cy + sin(ang) * (q * 0.15f + 0.05f), 0.005f, (1f - q) * 0.8f, c.col)
            }
        }
        3 -> {
            val per = 2.4f / c.sp
            val q = fract(t / per)
            c.glow(cx, cy, 0.2f + 1.6f * q, g * (1f - q) * 0.9f, c.col)
            c.glow(cx, cy, 0.1f + 0.5f * q, (1f - q), WHITE)
            c.add(SpriteKind.RING, cx, cy, 0.1f + 1.3f * q, 0.1f + 1.3f * q, 0f, (1f - q), c.col)
            for (j in 0 until 16) {
                val ang = j * TAU / 16f + 0.3f * hash(j, 1)
                val a = 0.05f + 0.6f * q
                val b = a + 0.1f + 0.25f * (1f - q)
                c.seg(cx + cos(ang) * a / ASP, cy + sin(ang) * a, cx + cos(ang) * b / ASP, cy + sin(ang) * b, 0.006f, (1f - q), c.col)
            }
        }
        4 -> {
            val q = fract(t * 1.2f * c.sp)
            c.add(SpriteKind.RING, cx, cy, 0.1f + 0.5f * q, 0.1f + 0.5f * q, 0f, (1f - q) * 0.9f, c.col)
            c.glow(cx, cy, 0.3f + 0.2f * exp(-6f * q), 0.5f * g, c.col)
        }
        5 -> {
            for (k in 0 until 3) {
                val s = (0.7f + 0.3f * k) * (1f + 0.04f * sin(t * 2f * c.sp + k))
                c.add(SpriteKind.RING, cx, cy, s, s, 0f, 0.35f * (0.6f + 0.4f * sin(t * 3f * c.sp + k * 2f)) + 0.1f, c.col)
            }
            for (i in 0 until 24) {
                val ang = i * TAU / 24f + t * 0.3f * c.sp
                c.glow(cx + cos(ang) * 0.5f / ASP, cy + sin(ang) * 0.5f, 0.02f, 0.2f + 0.4f * abs(sin(t * 2f + i)), c.col)
            }
            c.vig(0.1f + 0.2f * g, c.col)
        }
        6 -> {
            val rot = t * 0.5f * c.sp
            c.add(SpriteKind.RING, cx, cy, 2f * r0, 2f * r0, 0f, 0.9f, c.col)
            c.add(SpriteKind.RING, cx, cy, 1.5f * r0, 1.5f * r0, 0f, 0.7f, c.col)
            for (k in 0 until 5) {
                val a0 = rot + k * TAU / 5f
                val a1 = rot + ((k + 2) % 5) * TAU / 5f
                c.seg(cx + cos(a0) * r0 * 0.97f / ASP, cy + sin(a0) * r0 * 0.97f, cx + cos(a1) * r0 * 0.97f / ASP, cy + sin(a1) * r0 * 0.97f, 0.004f, 0.9f, c.col)
            }
            for (k in 0 until 24) {
                val a = -rot + k * TAU / 24f
                c.block(cx + cos(a) * r0 * 1.08f / ASP, cy + sin(a) * r0 * 1.08f, 0.004f, 0.02f, 0.8f, c.col, a * 57.29578f + 90f)
            }
            c.glow(cx, cy, r0 * 1.4f, 0.3f * g + 0.1f, c.col)
        }
        7 -> {
            for (i in 0 until (10 + 30 * g).toInt()) {
                val x = fract(hash(i, 1) + 0.02f * sin(t * 0.3f + i))
                val y = fract(hash(i, 2) - 0.05f * c.sp * t * (0.4f + hash(i, 5)))
                val tw = 0.5f + 0.5f * sin(t * (1.5f + 2f * hash(i, 3)) + i * 3f)
                val s = 0.015f + 0.03f * hash(i, 4)
                c.add(SpriteKind.SPARK, c.mx(x), c.my(y), s, s, 0f, tw, if (c.own) c.col else mixc(c.col, WHITE, hash(i, 6)))
            }
            fall(c, (10 + 40 * g).toInt(), SpriteKind.GLOW, 0.006f, 0.016f, 0.03f, 0.1f, 0f, 0.03f, 0f, 0.3f, 0.8f, { _ -> c.col }, up = true)
        }
        8 -> {
            val st = strike(c, 2.2f / (0.5f + e.speed * 1.5f))
            val f = strikeLight(st.second)
            c.fill(g * 0.35f * f, c.col)
            if (f > 0.05f) {
                val x0 = 0.15f + 0.7f * hash(st.first, 5)
                bolt(c, st.first * 7, c.mx(x0), c.my(0f), c.mx(x0 + (hash(st.first, 6) - 0.5f) * 0.3f), c.my(0.7f), f, c.col)
            }
        }
        9 -> {
            val step = floor(t * (12f + 10f * e.speed)).toInt()
            for (i in 0 until 3 + (4 * g).toInt()) {
                var x = hash(step * 5 + i, 1)
                var y = hash(step * 5 + i, 2)
                for (s in 0 until 5) {
                    val nx = x + (hash(step * 5 + i, 10 + s) - 0.5f) * 0.1f
                    val ny = y + (hash(step * 5 + i, 20 + s) - 0.5f) * 0.1f
                    c.seg(c.mx(x), c.my(y), c.mx(nx), c.my(ny), 0.005f, 0.8f, c.col)
                    c.seg(c.mx(x), c.my(y), c.mx(nx), c.my(ny), 0.002f, 1f, WHITE)
                    x = nx
                    y = ny
                }
            }
        }
        10 -> {
            val open = min(1f, c.lt / 1.2f)
            val r = r0 * 0.8f * open
            c.glow(cx, cy, 2.4f * r, 0.5f, c.col)
            c.dot(cx, cy, 1.2f * r, 0.6f, BLACK)
            for (k in 0 until 4) {
                val s = 2f * r * (1f - 0.18f * k)
                c.add(SpriteKind.RING, cx, cy, s, s * 0.55f, t * 40f * (if (k % 2 == 0) 1f else -1f) * c.sp + k * 45f, 0.8f, c.col)
            }
            for (i in 0 until 16) {
                val rr = r * (0.4f + 0.6f * fract(hash(i, 2) + t * 0.3f))
                val ang = hash(i, 1) * TAU + t * 2f * c.sp
                c.glow(cx + cos(ang) * rr / ASP, cy + sin(ang) * rr * 0.8f, 0.02f, 0.9f * open, mixc(c.col, WHITE, 0.5f))
            }
        }
        11 -> {
            c.add(SpriteKind.STREAK, cx, c.my(0.5f), 0.05f + 0.2f * g, 1.4f, 0f, 0.35f, c.col)
            c.add(SpriteKind.STREAK, cx, c.my(0.5f), 0.05f, 1.4f, 0f, 0.9f, WHITE)
            val q = fract(t * 0.8f * c.sp)
            c.add(SpriteKind.RING, cx, c.my(0.88f), 0.1f + 0.4f * q, (0.1f + 0.4f * q) * 0.3f, 0f, 1f - q, c.col)
            fall(c, (10 + 40 * g).toInt(), SpriteKind.GLOW, 0.008f, 0.02f, 0.2f, 0.5f, 0f, 0.01f, 0f, 0.5f, 1f, { _ -> mixc(c.col, WHITE, 0.4f) }, up = true)
        }
        12 -> {
            val sand = c.or(0xFFE8E0D0.toInt())
            for (i in 0 until (30 + 120 * g).toInt()) {
                val life = fract(hash(i, 2) + t * 0.15f * c.sp)
                val x = hash(i, 1) + life * 0.3f + e.lean * 0.2f * life
                val y = hash(i, 4) - life * 0.25f
                val s = 0.005f + 0.012f * hash(i, 3)
                c.block(c.mx(x), c.my(y), s, s, (1f - life) * 0.9f, sand, life * 200f * (hash(i, 7) - 0.5f))
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- sparkles, fire, space

private fun sparkle(c: C) {
    val g = c.g
    val t = c.t
    when (c.style) {
        0 -> for (i in 0 until (10 + 40 * g).toInt()) {
            val tw = 0.5f + 0.5f * sin(t * (1.5f + 2.5f * hash(i, 3)) * c.sp + i * 3.1f)
            val s = (0.02f + 0.04f * hash(i, 4)) * (0.4f + 0.6f * tw)
            c.add(SpriteKind.SPARK, c.mx(hash(i, 1)), c.my(hash(i, 2)), s, s, 0f, tw, c.col)
        }
        1 -> {
            val step = floor(t * 12f * c.sp).toInt()
            for (i in 0 until (40 + 160 * g).toInt()) {
                if (hash(i + step * 3, 1) > 0.6f) {
                    val cc = if (c.own) c.col else if (i % 2 == 0) WHITE else 0xFFFFD466.toInt()
                    if (i % 9 == 0) c.add(SpriteKind.SPARK, c.mx(hash(i, 2)), c.my(hash(i, 3)), 0.02f, 0.02f, 0f, 0.9f, cc)
                    else c.glow(c.mx(hash(i, 2)), c.my(hash(i, 3)), 0.006f + 0.008f * hash(i, 4), 0.9f, cc)
                }
            }
        }
        2 -> {
            fall(c, (30 + 120 * g).toInt(), SpriteKind.GLOW, 0.004f, 0.012f, 0.02f, 0.06f, 0f, 0.03f, 0f, 0.3f, 1f, { _ -> c.or(0xFFFFD466.toInt()) }, up = true)
            for (i in 0 until 8) c.add(SpriteKind.SPARK, c.mx(hash(i, 1)), c.my(hash(i, 2)), 0.025f, 0.025f, 0f, abs(sin(t * 1.4f + i * 2f)), c.or(0xFFFFE08A.toInt()))
        }
        3 -> fallK(c, (14 + 60 * g).toInt(), { i -> if (i % 3 == 0) SpriteKind.SPARK else SpriteKind.GLOW }, 0.012f, 0.03f, 0.03f, 0.1f, 0f, 0.04f, 0f, 0.5f, 1f, pal(c, RAINBOW), up = true)
        4 -> for (i in 0 until (20 + 90 * g).toInt()) {
            val x = fract(hash(i, 1) + sin(t * (0.1f + 0.2f * hash(i, 3)) * c.sp + i) * 0.05f)
            val y = fract(hash(i, 2) + cos(t * (0.1f + 0.2f * hash(i, 5)) * c.sp + i) * 0.05f)
            c.glow(c.mx(x), c.my(y), 0.006f + 0.016f * hash(i, 4), 0.2f + 0.6f * abs(sin(t * 0.7f + i)), c.col)
        }
        5 -> {
            val cc = c.or(0xFFFFE9A8.toInt())
            for (k in 0 until 24) {
                val tk = t - k * 0.03f
                val x = 0.5f + 0.35f * sin(tk * 0.9f * c.sp)
                val y = 0.5f + 0.25f * sin(tk * 1.7f * c.sp)
                c.glow(c.mx(x), c.my(y), 0.04f * (1f - k / 24f), 1f - k / 24f, cc)
            }
            c.add(SpriteKind.SPARK, c.mx(0.5f + 0.35f * sin(t * 0.9f * c.sp)), c.my(0.5f + 0.25f * sin(t * 1.7f * c.sp)), 0.05f, 0.05f, t * 90f, 1f, WHITE)
        }
        else -> Unit
    }
}

private fun flames(c: C, n: Int, height: Float, size: Float, xMin: Float, xMax: Float) {
    val base = c.or(0xFFFF8A1E.toInt())
    for (i in 0 until n) {
        val life = fract(hash(i, 2) + t0(c) * 0.9f * c.sp * (0.6f + 0.8f * hash(i, 5)))
        val x = xMin + (xMax - xMin) * hash(i, 1) + sin(c.t * 3f + i) * 0.015f + c.e.lean * 0.05f * life
        val y = 1.02f - life * height
        val s = (size + size * hash(i, 4)) * (1f - life * 0.8f)
        val cc = if (life > 0.6f) mixc(base, 0xFFD42020.toInt(), (life - 0.6f) / 0.4f) else mixc(0xFFFFE08A.toInt(), base, life / 0.6f)
        c.add(SpriteKind.GLOW, c.mx(x), c.my(y), s, 0f, 0f, (1f - life) * 0.5f, cc)
    }
}

private fun t0(c: C): Float = c.t

private fun fire(c: C) {
    val g = c.g
    val t = c.t
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    when (c.style) {
        0 -> flames(c, (40 + 100 * g).toInt(), 0.25f + 0.15f * g, 0.06f, 0.1f, 0.9f)
        1 -> flames(c, (60 + 140 * g).toInt(), 0.5f + 0.2f * g, 0.09f, 0.15f, 0.85f)
        2 -> {
            val r = 0.3f * min(c.e.h, c.e.w * ASP)
            val base = c.or(0xFFFF8A1E.toInt())
            for (i in 0 until 48) {
                val ang = i * TAU / 48f + t * 0.3f * c.sp
                val life = fract(hash(i, 2) + t * 0.9f * c.sp * (0.6f + 0.8f * hash(i, 5)))
                val rr = r + life * 0.12f
                val cc = if (life > 0.6f) mixc(base, 0xFFD42020.toInt(), (life - 0.6f) / 0.4f) else mixc(0xFFFFE08A.toInt(), base, life / 0.6f)
                c.glow(cx + cos(ang) * rr / ASP, cy + sin(ang) * rr, 0.07f * (1f - life * 0.7f), (1f - life) * 0.55f, cc)
            }
        }
        3 -> {
            c.fill(0.05f * g, 0xFFFF6A00.toInt())
            flames(c, (70 + 150 * g).toInt(), 0.4f, 0.08f, -0.02f, 1.02f)
        }
        4 -> {
            c.fill(0.04f, c.or(0xFFFFC080.toInt()))
            for (i in 0 until 14) {
                val life = fract(hash(i, 2) + t * 0.12f * c.sp)
                c.add(SpriteKind.STREAK, c.mx(hash(i, 1) + 0.01f * sin(t * 2f + i)), c.my(1f - life), 0.05f, 0.3f, 0f, (0.05f + 0.06f * g) * sin(life * 3.1416f), c.or(0xFFFFE8C8.toInt()))
            }
        }
        5 -> {
            c.fill((0.12f + 0.2f * g) * (0.8f + 0.2f * sin(t * 1.5f * c.sp)), c.or(0xFFFF4A10.toInt()))
            c.vig(0.4f + 0.4f * g, 0xFF500800.toInt())
            fall(c, (10 + 40 * g).toInt(), SpriteKind.GLOW, 0.008f, 0.02f, 0.05f, 0.15f, 0.05f, 0.03f, 0f, 0.4f, 0.9f, { _ -> 0xFFFFA040.toInt() }, up = true)
        }
        6 -> {
            val a = 0.06f + 0.1f * hash(floor(t * 12f).toInt(), 3)
            c.fill(a * (0.5f + g), c.or(0xFFFF9A3C.toInt()))
            c.vig(0.35f + 0.3f * g, 0xFF1A0A00.toInt())
            c.glow(c.mx(0.5f + 0.03f * sin(t * 3f)), c.my(0.6f), 1.2f, 0.1f + 0.1f * hash(floor(t * 12f).toInt(), 4), c.or(0xFFFFB050.toInt()))
        }
        7 -> {
            val per = 3.2f / c.sp
            val ph = t % per
            if (ph < 1.4f) {
                val q = ph / 1.4f
                c.fill(g * 0.9f * exp(-12f * ph), WHITE)
                c.glow(cx, cy, 0.2f + 1.5f * q, (1f - q) * 0.9f, c.or(0xFFFF8A1E.toInt()))
                c.glow(cx, cy, 0.1f + 0.8f * q, (1f - q) * 0.9f, 0xFFFFE08A.toInt())
                c.add(SpriteKind.RING, cx, cy, 0.1f + 1.6f * q, 0.1f + 1.6f * q, 0f, (1f - q) * 0.7f, WHITE)
                c.add(SpriteKind.WISP, cx, cy - q * 0.1f, 0.3f + 0.8f * q, 0.3f + 0.8f * q, hash(1, 1) * 360f, q * (1f - q) * 2f, 0xFF2A2622.toInt())
                for (j in 0 until 20) {
                    val ang = hash(j, 1) * TAU
                    val r = q * (0.2f + 0.5f * hash(j, 2))
                    c.dot(cx + cos(ang) * r / ASP, cy + sin(ang) * r + 0.1f * q * q, 0.01f + 0.02f * hash(j, 3) * (1f - q), 1f - q, if (j % 2 == 0) 0xFF3A2A20.toInt() else 0xFFFF8A1E.toInt())
                }
            }
        }
        else -> Unit
    }
}

private fun space(c: C) {
    val g = c.g
    val t = c.t
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    when (c.style) {
        0 -> for (i in 0 until (30 + 150 * g).toInt()) {
            val a = 0.2f + 0.8f * (0.5f + 0.5f * sin(t * (1f + 2f * c.e.speed) * (0.5f + hash(i, 3)) + i * 2.7f))
            val x = fract(hash(i, 1) + 0.003f * t * (1f + 2f * c.e.lean))
            if (i % 12 == 0) c.add(SpriteKind.SPARK, c.mx(x), c.my(hash(i, 2) * 0.9f), 0.03f, 0.03f, 0f, a, c.col)
            else c.dot(c.mx(x), c.my(hash(i, 2) * 0.9f), 0.003f + 0.007f * hash(i, 4), a, c.col)
        }
        1 -> for (i in 0 until (60 + 200 * g).toInt()) {
            val ang = hash(i, 1) * TAU
            val q = fract(hash(i, 2) + t * 0.4f * c.sp * (0.5f + hash(i, 3)))
            val r = q * q * 0.9f
            val len = 0.02f + 0.2f * q * q
            c.seg(cx + cos(ang) * r / ASP, cy + sin(ang) * r, cx + cos(ang) * (r + len) / ASP, cy + sin(ang) * (r + len), 0.002f + 0.004f * q, q, c.col)
        }
        2 -> {
            val slots = 3 + (6 * g).toInt()
            val dir = if (c.e.lean < 0f) -1f else 1f
            for (i in 0 until slots) {
                val cycle = 1.5f + 1.5f * hash(i, 3)
                val sh = t + hash(i, 4) * cycle
                val local = sh % cycle
                val k = floor(sh / cycle).toInt()
                val dur = 0.8f
                if (local >= dur) continue
                val q = local / dur
                val x0 = (if (dir > 0f) 0.3f + 0.7f * hash(i + k * 17, 1) else 0.7f * hash(i + k * 17, 1))
                val x = x0 - dir * 0.5f * q
                val y = -0.05f + 0.75f * q
                val fade = sin(q * 3.1416f)
                c.seg(x + dir * 0.18f, y - 0.25f, x, y, 0.006f, fade * 0.8f, c.col)
                c.glow(c.mx(x), c.my(y), 0.02f, fade, WHITE)
            }
        }
        3 -> {
            val cols = intArrayOf(0xFF7B3BFF.toInt(), 0xFFFF3B9A.toInt(), 0xFF3B8BFF.toInt())
            for (i in 0 until 7) {
                val w = 0.8f + 0.9f * hash(i, 4)
                c.add(SpriteKind.WISP, c.mx(hash(i, 1)), c.my(hash(i, 2)), w, w, t * 3f * (if (i % 2 == 0) 1f else -1f) * c.sp + hash(i, 6) * 360f, 0.1f + 0.2f * g, if (c.own) c.col else cols[i % 3])
            }
            for (i in 0 until 40) c.dot(c.mx(hash(i + 50, 1)), c.my(hash(i + 50, 2)), 0.004f, 0.3f + 0.6f * abs(sin(t + i)), WHITE)
        }
        4 -> {
            c.glow(cx, cy, 0.5f, 0.5f, c.or(0xFFFFE9C8.toInt()))
            for (i in 0 until (80 + 200 * g).toInt()) {
                val arm = i % 2
                val u = fract(hash(i, 1))
                val r = 0.03f + 0.45f * u
                val ang = u * 5.5f + arm * 3.1416f + t * 0.15f * c.sp
                c.dot(cx + cos(ang) * r * 0.9f, cy + sin(ang) * r * 0.5f, 0.004f + 0.01f * hash(i, 4), 0.9f - 0.6f * u, if (c.own) c.col else mixc(0xFFFFFFFF.toInt(), 0xFF7BA8FF.toInt(), u))
            }
        }
        5 -> {
            val pulse = 0.85f + 0.15f * sin(t * 1.3f * c.sp)
            val sun = c.or(0xFFFFB347.toInt())
            c.fill(0.04f + 0.08f * g, sun)
            c.glow(c.mx(0.9f), c.my(0.05f), 1.6f, (0.25f + 0.3f * g) * pulse, sun)
            c.glow(c.mx(0.9f), c.my(0.05f), 0.4f, 0.7f * pulse, WHITE)
            for (i in 0 until 6) {
                val phi = 200f + 20f * i + 6f * sin(t * 0.6f + i)
                val rad = phi * 0.017453f
                c.add(SpriteKind.STREAK, c.mx(0.9f) + sin(rad) * 0.7f / ASP, c.my(0.05f) - cos(rad) * 0.7f, 0.05f, 1.4f, -phi + 180f, 0.08f * pulse, sun)
            }
        }
        6 -> {
            c.fill(0.2f * g, BLACK)
            c.glow(cx, cy, 0.75f, 0.5f + 0.3f * g, c.or(0xFFFFE2A0.toInt()))
            c.dot(cx, cy, 0.46f, 1f, BLACK)
            c.add(SpriteKind.RING, cx, cy, 0.5f, 0.5f, 0f, 0.8f, c.or(0xFFFFE2A0.toInt()))
        }
        7 -> {
            val sizes = floatArrayOf(0.5f, 0.8f, 1.1f)
            val angs = floatArrayOf(-20f, 25f, 80f)
            for (k in 0 until 3) {
                c.add(SpriteKind.RING, cx, cy, sizes[k], sizes[k] * 0.35f, angs[k], 0.6f, c.col)
                val th = t * (0.8f - 0.2f * k) * c.sp + k * 2f
                val a = sizes[k] / 2f
                val b = sizes[k] * 0.35f / 2f
                val ph = angs[k] * 0.017453f
                val ex = a * cos(th)
                val ey = b * sin(th)
                val rx = ex * cos(ph) - ey * sin(ph)
                val ry = ex * sin(ph) + ey * cos(ph)
                c.glow(cx + rx / ASP, cy + ry, 0.035f, 1f, if (k == 0) WHITE else c.col)
            }
            c.glow(cx, cy, 0.12f, 0.8f, c.or(0xFFFFE2A0.toInt()))
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- wind, lightning, water

private fun windStreaks(c: C, n: Int, lenMin: Float, lenMax: Float, th: Float, vMin: Float, vMax: Float, vertical: Boolean, aMin: Float, aMax: Float, gust: Float) {
    val dirn = if (c.e.lean < 0f) -1f else 1f
    for (i in 0 until n) {
        val v = (vMin + (vMax - vMin) * hash(i, 5)) * c.sp
        val len = lenMin + (lenMax - lenMin) * hash(i, 4)
        val a = (aMin + (aMax - aMin) * hash(i, 6)) * gust
        if (vertical) {
            c.add(SpriteKind.STREAK, c.mx(hash(i, 1)), c.my(1f - fract(hash(i, 2) + v * c.t)), th, len, 0f, a, c.col)
        } else {
            c.add(SpriteKind.STREAK, c.mx(fract(hash(i, 1) + dirn * v * c.t)), c.my(hash(i, 2)), th, len, 90f, a, c.col)
        }
    }
}

private fun wind(c: C) {
    val g = c.g
    val t = c.t
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    when (c.style) {
        0 -> windStreaks(c, (10 + 40 * g).toInt(), 0.15f, 0.5f, 0.002f, 0.2f, 0.5f, false, 0.12f, 0.35f, 1f)
        1 -> {
            val s = sin(t * 0.8f * c.sp)
            windStreaks(c, (20 + 80 * g).toInt(), 0.2f, 0.7f, 0.0025f, 0.5f, 1.2f, false, 0.12f, 0.4f, s * s)
        }
        2 -> windStreaks(c, (10 + 40 * g).toInt(), 0.15f, 0.5f, 0.002f, 0.2f, 0.5f, true, 0.12f, 0.35f, 1f)
        3 -> for (i in 0 until (20 + 60 * g).toInt()) {
            val r = 0.1f + 0.5f * hash(i, 2)
            val ang = hash(i, 1) * TAU + t * 0.8f * c.sp / (0.4f + r)
            val a2 = ang + 0.25f
            c.seg(cx + cos(ang) * r * 0.9f, cy + sin(ang) * r * 0.55f, cx + cos(a2) * r * 0.9f, cy + sin(a2) * r * 0.55f, 0.003f, 0.15f + 0.3f * hash(i, 6), c.col)
        }
        4 -> {
            val sandc = c.or(0xFFC9B48A.toInt())
            val cx0 = 0.3f + 0.4f * sin(t * 0.2f)
            for (i in 0 until (40 + 100 * g).toInt()) {
                val h = fract(hash(i, 2) + t * 0.15f * c.sp)
                val rad = 0.03f + 0.12f * h
                val ang = hash(i, 1) * TAU + t * 4f * c.sp + h * 6f
                val kind = if (i % 10 == 0) SpriteKind.DRY_LEAF else SpriteKind.DOT
                val s = if (i % 10 == 0) 0.03f else 0.006f + 0.01f * hash(i, 4)
                c.add(kind, c.mx(cx0 + cos(ang) * rad), c.my(1f - h * 0.7f + sin(ang) * rad * 0.2f), s, s, ang * 57.29578f, 0.4f + 0.5f * (1f - h * 0.5f), sandc)
            }
        }
        5 -> {
            c.fill(0.06f + 0.08f * g, BLACK)
            for (k in 0 until 14) {
                val q = k / 13f
                val w = 0.12f + 0.5f * (1f - q)
                c.add(SpriteKind.WISP, c.mx(0.5f + 0.06f * sin(t * 1.2f + k * 0.6f) * (1f + q)), c.my(0.1f + 0.85f * q), w, w * 0.5f, t * 60f * c.sp * (if (k % 2 == 0) 1f else -1f), 0.2f + 0.3f * g, c.or(0xFF5A5A5A.toInt()))
            }
        }
        6, 7 -> for (i in 0 until (30 + 90 * g).toInt()) {
            val ang = hash(i, 1) * TAU
            val q0 = fract(hash(i, 2) + t * 0.4f * c.sp * (0.5f + hash(i, 3)))
            val q = if (c.style == 6) q0 else 1f - q0
            val r = 0.05f + q * 0.9f
            c.seg(cx + cos(ang) * r / ASP, cy + sin(ang) * r, cx + cos(ang) * (r + 0.08f * q) / ASP, cy + sin(ang) * (r + 0.08f * q), 0.002f + 0.003f * q, 0.2f + 0.2f * hash(i, 6), c.col)
        }
        else -> Unit
    }
}

private fun lightning(c: C) {
    val g = c.g
    val sp = 0.5f + c.e.speed * 1.5f
    when (c.style) {
        0 -> {
            val f = strikeLight(strike(c, 4f / sp).second)
            c.fill(g * 0.8f * f, c.or(WHITE))
            c.fill(0.04f * f, 0xFF3050FF.toInt())
        }
        1, 2 -> {
            val st = strike(c, (if (c.style == 1) 3.5f else 1.6f) / sp)
            val f = strikeLight(st.second)
            c.fill(g * 0.5f * f, c.or(WHITE))
            if (f > 0.05f) {
                val x0 = 0.15f + 0.7f * hash(st.first, 5)
                bolt(c, st.first * 7, c.mx(x0), c.my(0f), c.mx(x0 + (hash(st.first, 6) - 0.5f) * 0.3f), c.my(0.55f + 0.3f * hash(st.first, 7)), f, c.or(0xFFBFD8FF.toInt()))
            }
        }
        3 -> {
            val st = strike(c, 2.4f / sp)
            val f = strikeLight(st.second)
            c.glow(c.mx(0.2f + 0.6f * hash(st.first, 5)), c.my(0.12f), 0.9f, f * g * 0.6f, c.or(0xFFBFD8FF.toInt()))
            c.fill(0.1f * f * g, c.or(0xFFBFD8FF.toInt()))
        }
        4 -> {
            val st = strike(c, 4f / sp)
            val f = strikeLight(st.second)
            if (f > 0.05f) {
                var px = 0.05f
                var py = 0.18f
                for (k in 1..14) {
                    val nx = 0.05f + 0.9f * k / 14f
                    val ny = 0.18f + (hash(st.first * 20 + k, 1) - 0.5f) * 0.1f
                    c.seg(c.mx(px), c.my(py), c.mx(nx), c.my(ny), 0.008f, f * 0.7f, c.or(0xFFBFD8FF.toInt()))
                    c.seg(c.mx(px), c.my(py), c.mx(nx), c.my(ny), 0.003f, f, WHITE)
                    if (k % 3 == 0) c.seg(c.mx(nx), c.my(ny), c.mx(nx + (hash(st.first * 20 + k, 2) - 0.5f) * 0.1f), c.my(ny + 0.15f), 0.004f, f * 0.6f, c.col)
                    px = nx
                    py = ny
                }
                c.fill(g * 0.35f * f, c.or(WHITE))
            }
        }
        5 -> {
            val f = strikeLight(strike(c, 3f / sp).second)
            c.vig(g * 0.9f * f, c.or(WHITE))
            c.fill(0.2f * f, c.or(WHITE))
        }
        else -> Unit
    }
}

private fun water(c: C) {
    val g = c.g
    val t = c.t
    when (c.style) {
        0 -> for (i in 0 until (5 + 10 * g).toInt()) {
            val raw = hash(i, 2) + t * (0.3f + 0.3f * hash(i, 3)) * c.sp
            val k = floor(raw).toInt()
            val q = raw - k
            val s = 0.02f + 0.3f * q
            val x = c.mx(hash(i + k * 13, 1))
            val y = c.my(0.45f + 0.5f * hash(i + k * 13, 4))
            c.add(SpriteKind.RING, x, y, s, s * 0.35f, 0f, (1f - q) * 0.7f, c.col)
            val q2 = max(0f, q - 0.2f)
            c.add(SpriteKind.RING, x, y, 0.02f + 0.3f * q2, (0.02f + 0.3f * q2) * 0.35f, 0f, (1f - q2) * 0.4f, c.col)
        }
        1 -> {
            val per = 2.2f / c.sp
            val k = floor(t / per).toInt()
            val q = (t % per) / per
            val cx = c.mx(0.3f + 0.4f * hash(k, 1))
            val cy = c.my(0.8f)
            c.add(SpriteKind.RING, cx, cy, 0.05f + 0.4f * q, (0.05f + 0.4f * q) * 0.3f, 0f, (1f - q) * 0.8f, c.col)
            for (j in 0 until 18) {
                val ang = -3.1416f * (0.15f + 0.7f * hash(j, 1))
                val v = 0.3f + 0.4f * hash(j, 2)
                c.dot(cx + cos(ang) * v * q * 0.6f / ASP, cy + sin(ang) * v * q * 0.9f + 0.5f * q * q * 0.6f, 0.01f + 0.015f * hash(j, 3), (1f - q) * 0.9f, c.col)
            }
        }
        2 -> glassDrops(c, (8 + 30 * g).toInt(), 1.8f)
        3 -> {
            c.fill(0.1f + 0.2f * g, c.or(0xFF1E6FB0.toInt()))
            c.vig(0.35f, 0xFF001830.toInt())
            for (i in 0 until 5) c.add(SpriteKind.STREAK, c.mx(0.1f + 0.2f * i + 0.04f * sin(t * 0.4f * c.sp + i)), c.my(0.5f), 0.1f + 0.1f * hash(i, 3), 2.2f, -12f + 6f * sin(t * 0.3f + i), 0.04f + 0.09f * g, 0xFFBFEFFF.toInt())
            for (i in 0 until 40) c.glow(c.mx(fract(hash(i, 1) + sin(t * 0.5f * c.sp + i) * 0.05f)), c.my(fract(hash(i, 2) + cos(t * 0.4f * c.sp + i) * 0.05f)), 0.02f + 0.03f * hash(i, 4), 0.08f + 0.17f * hash(i, 5), 0xFFBFEFFF.toInt())
            fall(c, 10, SpriteKind.RING, 0.012f, 0.04f, 0.05f, 0.12f, 0f, 0.03f, 0f, 0.4f, 0.8f, { _ -> WHITE }, up = true)
        }
        4 -> for (i in 0 until (30 + 100 * g).toInt()) {
            val life = fract(hash(i, 2) + t * 0.5f * c.sp)
            val y = 1f - 0.35f * sin(life * 3.1416f) * (0.4f + 0.6f * hash(i, 3))
            c.add(SpriteKind.DOT, c.mx(fract(hash(i, 1) + c.e.lean * 0.1f * life)), c.my(y), 0.006f + 0.014f * hash(i, 4), 0f, 0f, sin(life * 3.1416f) * 0.9f, c.or(WHITE))
        }
        5 -> {
            c.block(0.5f, 0.9f, 2.4f, 0.3f, 0.12f * g + 0.04f, 0xFF2A6FB0.toInt())
            for (row in 0 until 4) {
                val y0 = 0.72f + row * 0.07f
                for (k in 0 until 40) {
                    val u0 = k / 40f
                    val u1 = (k + 1) / 40f
                    val y1 = y0 + 0.012f * sin(u0 * TAU * 3f + t * (1f + row * 0.3f) * c.sp + row)
                    val y2 = y0 + 0.012f * sin(u1 * TAU * 3f + t * (1f + row * 0.3f) * c.sp + row)
                    c.seg(c.mx(u0), c.my(y1), c.mx(u1), c.my(y2), 0.004f, 0.4f - row * 0.06f, c.or(WHITE))
                }
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- mood

private fun mood(c: C) {
    val g = c.g
    val t = c.t
    val flick = hash(floor(t * 12f).toInt(), 3)
    val ramp = (c.lt / (if (c.e.durSec > 0f) c.e.durSec else 6f)).coerceIn(0f, 1f)
    when (c.style) {
        0 -> {
            c.fill((0.06f + 0.14f * g) * (0.7f + 0.3f * sin(t * 0.8f * c.sp)), c.or(WHITE))
            c.vig(0.3f + 0.3f * g, c.or(WHITE))
            for (k in 0 until 4) c.glow(c.mx(0.5f + 0.4f * sin(t * 0.2f * c.sp + k * 1.5f)), c.my(0.5f + 0.35f * cos(t * 0.17f * c.sp + k * 2.3f)), 0.8f, 0.08f + 0.1f * g, mixc(RAINBOW[k], WHITE, 0.6f))
        }
        1 -> {
            c.vig((0.3f + 0.5f * g) * (0.6f + 0.4f * sin(t * 3f * c.sp)), c.or(0xFFB00000.toInt()))
            c.fill(0.1f + 0.15f * g, BLACK)
            if (hash(floor(t * 9f).toInt(), 5) < 0.15f) c.fill(0.3f * g, BLACK)
        }
        2 -> {
            c.fill(0.22f + 0.25f * g, c.or(0xFF8C5A2B.toInt()))
            c.vig(0.2f + 0.3f * hash(floor(t * 8f).toInt(), 1), WHITE)
            grain(c, 60, 0.2f)
        }
        3 -> {
            val q = 0.5f + 0.5f * sin(t * 0.9f * c.sp)
            c.vig(0.3f + 0.6f * g * q, BLACK)
            c.fill(0.05f + 0.2f * g * (1f - q), c.or(WHITE))
        }
        4 -> {
            c.vig(0.1f + 0.7f * g * ramp, BLACK)
            val beat = exp(-fract(t * (1f + 1.5f * ramp)) * 6f)
            c.vig(0.25f * g * beat * ramp, 0xFF600000.toInt())
        }
        5 -> {
            val rp = (c.lt / 1.8f).coerceIn(0f, 1f)
            c.fill((1f - rp) * 0.85f, BLACK)
            c.vig(0.3f + 0.2f * g, BLACK)
            c.glow(c.mx(rp * 1.4f - 0.2f), c.my(0.4f), 0.8f, (1f - rp) * 0.6f, c.or(0xFFFFE2A0.toInt()))
        }
        6 -> {
            c.vig(0.4f + 0.3f * g, BLACK)
            for (i in 0 until 6) {
                val w = 0.6f + 0.8f * hash(i, 4)
                c.add(SpriteKind.WISP, c.mx(fract(hash(i, 1) + 0.02f * t * c.sp * (if (i % 2 == 0) 1f else -1f))), c.my(hash(i, 2)), w, w * 0.7f, hash(i, 6) * 360f, 0.25f + 0.3f * g, BLACK)
            }
        }
        7 -> {
            c.fill(0.3f + 0.35f * g, BLACK)
            c.vig(0.4f + 0.4f * g, BLACK)
            c.glow(c.mx(0.5f), c.my(1.05f), 1.4f, 0.1f * g, 0xFFB01010.toInt())
        }
        8 -> {
            val step = floor(t * (8f + 10f * c.e.speed)).toInt()
            if (hash(step, 1) < 0.35f) c.fill(0.5f + 0.4f * g * hash(step, 2), BLACK)
            c.fill(0.05f, c.or(0xFFB00000.toInt()))
            c.vig(0.35f, 0xFF200000.toInt())
        }
        9 -> {
            val pale = c.or(0xFFBFE8FF.toInt())
            c.vig(0.3f, 0xFF001830.toInt())
            c.fill(0.05f, pale)
            fall(c, 5, SpriteKind.GLOW, 0.15f, 0.4f, 0.02f, 0.06f, 0f, 0.04f, 0f, 0.06f + 0.14f * g, 0.2f, { _ -> pale }, up = true)
        }
        10 -> {
            val pc = c.or(0xFFA040FF.toInt())
            c.vig((0.3f + 0.5f * g) * (0.7f + 0.3f * sin(t * 2f * c.sp)), pc)
            wisps(c, 6, true, 0f, 0.2f, 0.5f, 0.15f + 0.2f * g, pc, 0.08f)
        }
        11 -> {
            val gc = c.or(0xFF3DFF8A.toInt())
            val pulse = 0.5f + 0.5f * sin(t * 1.5f * c.sp)
            c.fill(0.08f + 0.15f * g, gc)
            c.glow(c.mx(0.5f), c.my(0.5f), 1.4f, 0.15f * pulse * g + 0.05f, gc)
            c.vig(0.4f, 0xFF001A08.toInt())
        }
        12 -> {
            val a = g * 0.45f * (0.5f + 0.5f * sin(t * (3f + 4f * c.e.speed) * 3.1416f))
            c.fill(a, c.or(0xFFFF1A1A.toInt()))
            c.vig(a * 1.4f, c.or(0xFFFF1A1A.toInt()))
        }
        13 -> {
            c.fill((0.04f + 0.08f * flick) * (0.5f + g), c.or(0xFFFFB050.toInt()))
            c.vig(0.3f + 0.2f * g, 0xFF1A0A00.toInt())
        }
        14 -> {
            c.fill(0.08f + 0.06f * g, 0xFFE0B060.toInt())
            c.vig(0.35f + 0.3f * g, 0xFF3A2A12.toInt())
            c.glow(c.mx(0.15f), c.my(0.1f), 1.2f, 0.12f * g + 0.05f, 0xFFFFD27A.toInt())
            for (i in 0 until (20 + 60 * g).toInt()) {
                val x = fract(hash(i, 1) + sin(t * 0.2f + i) * 0.03f)
                val y = fract(hash(i, 2) - 0.012f * c.sp * t * (0.5f + hash(i, 5)))
                c.glow(c.mx(x), c.my(y), 0.004f + 0.01f * hash(i, 4), 0.25f + 0.5f * abs(sin(t * (0.6f + hash(i, 3)) + i)), c.or(0xFFFFE6B0.toInt()))
            }
        }
        15 -> {
            c.fill(0.06f + 0.1f * g, c.or(0xFFFFC870.toInt()))
            c.glow(c.mx(0.88f), c.my(0.08f), 1.3f, 0.15f + 0.2f * g, 0xFFFFE2A0.toInt())
            for (i in 0 until 12) {
                val life = fract(hash(i, 2) + t * 0.12f * c.sp)
                c.add(SpriteKind.STREAK, c.mx(hash(i, 1) + 0.01f * sin(t * 2f + i)), c.my(1f - life), 0.05f, 0.3f, 0f, (0.05f + 0.06f * g) * sin(life * 3.1416f), 0xFFFFE8C8.toInt())
            }
        }
        16 -> {
            c.vig((0.35f + 0.4f * g) * (0.8f + 0.2f * hash(floor(t * 10f).toInt(), 2)), c.or(0xFFFF6A00.toInt()))
            c.vig(0.4f * g, 0xFF2A0A00.toInt())
            for (i in 0 until 40) {
                val side = i % 3
                val life = fract(hash(i, 2) + t * 0.8f * c.sp * (0.6f + 0.8f * hash(i, 5)))
                val u = hash(i, 1)
                val x = if (side == 0) u else if (side == 1) 0.02f else 0.98f
                val y = if (side == 0) 1f - life * 0.18f else 0.2f + 0.8f * u - life * 0.05f
                c.glow(c.mx(x), c.my(y), 0.06f * (1f - life * 0.7f), (1f - life) * 0.35f, mixc(0xFFFFE08A.toInt(), 0xFFFF4A10.toInt(), life))
            }
        }
        else -> Unit
    }
}

// ---------------------------------------------------------------- entry points

// ---------------------------------------------------------------- lamps and room light

/** A soft cone of light from (x, y), as a row of growing soft glows. [ang] 0 = straight down, 90 = to the right. */
private fun beam(c: C, x: Float, y: Float, ang: Float, len: Float, w0: Float, w1: Float, a: Float, color: Int, steps: Int = 8) {
    val rad = ang * 0.017453f
    for (j in 0 until steps) {
        val p = (j + 0.5f) / steps
        c.glow(x + sin(rad) * len * p / ASP, y + cos(rad) * len * p, w0 + (w1 - w0) * p, a * (1f - 0.5f * p), color)
    }
}

/** The glow round a lamp: wide and faint, a middle halo, and a bright core. */
private fun lampGlow(c: C, x: Float, y: Float, color: Int, k: Float = 1f) {
    val g = c.g
    c.glow(x, y, 1.9f, g * 0.22f * k, color)
    c.glow(x, y, 0.95f, g * 0.38f * k, color)
    c.glow(x, y, 0.4f, (0.35f + 0.5f * g) * k, mixc(color, WHITE, 0.5f))
}

private fun ringD(c: C, x: Float, y: Float, diam: Float, a: Float, color: Int, flat: Float = 1f) {
    c.add(SpriteKind.RING, x, y, diam / 0.875f, diam / 0.875f * flat, 0f, a, color)
}

private fun room(c: C) {
    val g = c.g
    val t = c.t
    val warm = c.or(0xFFFFC46B.toInt())
    val candle = c.or(0xFFFFA23A.toInt())
    val moon = c.or(0xFFA9C4FF.toInt())
    val flick = 0.82f + 0.18f * hash(floor(t * 11f).toInt(), 3)
    val dark = 0.2f + 0.3f * g
    when (c.style) {
        0 -> { c.vig(dark, BLACK); lampGlow(c, c.mx(0.88f), c.my(0.3f), warm) }
        1 -> { c.vig(dark, BLACK); lampGlow(c, c.mx(0.12f), c.my(0.3f), warm) }
        2 -> {
            c.vig(dark + 0.1f, BLACK)
            beam(c, c.mx(0.5f), c.my(0.02f), 0f, 1.1f, 0.2f, 1.0f, g * 0.3f, warm)
            lampGlow(c, c.mx(0.5f), c.my(0.03f), warm, 0.8f)
        }
        3 -> {
            c.vig(dark + 0.1f, BLACK)
            beam(c, c.mx(0.2f), c.my(0.18f), 55f, 1.0f, 0.2f, 0.9f, g * 0.3f, warm)
            lampGlow(c, c.mx(0.2f), c.my(0.18f), warm, 0.7f)
        }
        4 -> { c.vig(dark, BLACK); lampGlow(c, c.mx(0.15f), c.my(0.65f), warm, 0.9f) }
        5 -> {
            c.vig(0.3f + 0.35f * g, BLACK)
            c.glow(c.mx(0.5f), c.my(0.62f), 1.1f, g * 0.3f * flick, candle)
            c.glow(c.mx(0.5f), c.my(0.62f), 0.3f, (0.4f + 0.5f * g) * flick, mixc(candle, WHITE, 0.4f))
            c.dot(c.mx(0.5f), c.my(0.6f), 0.02f, 0.9f * flick, mixc(candle, WHITE, 0.7f))
        }
        6 -> {
            c.vig(0.3f + 0.35f * g, BLACK)
            for (k in 0 until 2) {
                val f = 0.82f + 0.18f * hash(floor(t * 11f).toInt(), 3 + k * 5)
                val x = c.mx(if (k == 0) 0.36f else 0.64f)
                val y = c.my(if (k == 0) 0.66f else 0.62f)
                c.glow(x, y, 0.9f, g * 0.28f * f, candle)
                c.glow(x, y, 0.26f, (0.4f + 0.5f * g) * f, mixc(candle, WHITE, 0.4f))
                c.dot(x, y - 0.015f, 0.016f, 0.9f * f, mixc(candle, WHITE, 0.7f))
            }
        }
        7 -> {
            val x = c.mx(0.5f + 0.12f * sin(t * 0.9f * c.sp))
            c.vig(0.3f + 0.3f * g, BLACK)
            lampGlow(c, x, c.my(0.22f), candle, 0.9f * flick)
        }
        8 -> {
            c.vig(0.2f + 0.3f * g, BLACK)
            c.glow(c.mx(0.5f), c.my(1.0f), 1.9f, (0.2f + 0.4f * g) * flick, c.or(0xFFFF7A1A.toInt()))
            c.glow(c.mx(0.5f), c.my(0.95f), 0.8f, (0.3f + 0.4f * g) * flick, c.or(0xFFFFB04A.toInt()))
            c.fill(0.04f + 0.06f * g, c.or(0xFFFF7A1A.toInt()))
        }
        9 -> {
            c.fill(0.06f + 0.1f * g, c.or(0xFF1B2F7A.toInt()))
            beam(c, c.mx(0.12f), c.my(0.1f), 45f, 1.5f, 0.25f, 0.9f, g * 0.28f, moon)
            c.glow(c.mx(0.12f), c.my(0.1f), 0.5f, 0.4f + 0.3f * g, moon)
        }
        10 -> {
            val sun = c.or(0xFFFFE0A0.toInt())
            beam(c, c.mx(0.12f), c.my(0.08f), 45f, 1.5f, 0.25f, 0.9f, g * 0.35f, sun)
            c.glow(c.mx(0.1f), c.my(0.05f), 0.6f, 0.4f + 0.4f * g, sun)
            c.fill(0.04f + 0.06f * g, sun)
        }
        11 -> {
            val st = c.or(0xFFFFD98A.toInt())
            c.vig(dark, BLACK)
            beam(c, c.mx(0.82f), c.my(0.0f), 0f, 1.1f, 0.12f, 0.75f, g * 0.3f, st)
            c.glow(c.mx(0.82f), c.my(0.02f), 0.35f, 0.5f + 0.4f * g, st)
        }
        12, 13 -> {
            val neon = c.or(if (c.style == 12) 0xFFFF3EA5.toInt() else 0xFF3EA8FF.toInt())
            val on = if (hash(floor(t * 7f).toInt(), 8) < 0.07f) 0.35f else 1f
            val p = (0.85f + 0.15f * sin(t * 2f * c.sp)) * on
            c.fill(0.05f * p + 0.04f * g * p, neon)
            c.glow(c.mx(0.5f), c.my(0.4f), 1.6f, g * 0.3f * p, neon)
            c.glow(c.mx(0.5f), c.my(0.4f), 0.5f, (0.3f + 0.4f * g) * p, mixc(neon, WHITE, 0.4f))
        }
        14 -> {
            val v = 0.5f + 0.5f * hash(floor(t * 9f).toInt(), 6)
            c.vig(0.2f + 0.2f * g, BLACK)
            c.glow(c.mx(0.5f), c.my(1.0f), 1.8f, (0.15f + 0.3f * g) * v, c.or(0xFFB5D2FF.toInt()))
            c.fill(0.03f + 0.07f * g * v, c.or(0xFFB5D2FF.toInt()))
        }
        15 -> {
            c.vig(0.3f + 0.3f * g, BLACK)
            c.glow(c.mx(0.5f), c.my(0.78f), 0.7f, 0.2f + 0.4f * g, c.or(0xFFD6E8FF.toInt()))
            c.glow(c.mx(0.5f), c.my(0.78f), 0.25f, 0.4f + 0.3f * g, WHITE)
        }
        16 -> {
            val wob = 4f * sin(t * 0.8f * c.sp)
            c.vig(0.45f + 0.35f * g, BLACK)
            beam(c, c.mx(0.1f), c.my(0.85f), 115f + wob, 1.3f, 0.12f, 0.7f, g * 0.4f, c.or(0xFFFFF6D0.toInt()))
            c.glow(c.mx(0.1f), c.my(0.85f), 0.25f, 0.6f, c.or(0xFFFFF6D0.toInt()))
        }
        17 -> {
            val q = fract(t * 0.2f * c.sp)
            val col = c.or(0xFFFFF2C0.toInt())
            for (k in 0 until 2) {
                val x = c.mx(0.5f + (if (k == 0) -1f else 1f) * (0.03f + 0.1f * q))
                c.glow(x, c.my(0.6f), 0.1f + 1.2f * q, (0.3f + 0.6f * q) * (1f - 0.4f * q) * (0.4f + g), col)
            }
        }
        18 -> {
            c.vig(0.75f, BLACK)
            c.glow(c.mx(0.5f), c.my(0.5f), 1.0f, 0.1f + 0.2f * g, c.or(WHITE))
        }
        19 -> {
            val cols = intArrayOf(0xFFFF4B9A.toInt(), 0xFF4BA8FF.toInt(), 0xFFFFD84B.toInt())
            c.vig(0.3f + 0.3f * g, BLACK)
            for (k in 0 until 3) {
                val ang = 25f * sin(t * 0.7f * c.sp + k * 2.1f)
                val col = if (c.own) c.col else cols[k]
                beam(c, c.mx(0.2f + 0.3f * k), c.my(0.0f), ang, 1.2f, 0.12f, 0.6f, g * 0.3f, col)
                c.glow(c.mx(0.2f + 0.3f * k), c.my(0.02f), 0.25f, 0.6f, col)
            }
        }
        20 -> {
            val sun = c.or(0xFFFFE9A8.toInt())
            for (k in 0 until 3) beam(c, c.mx(0.05f + 0.12f * k), c.my(-0.05f), 30f + 6f * k, 1.6f, 0.15f, 0.55f, g * 0.2f, sun)
            for (i in 0 until 40) {
                val x = fract(hash(i, 1) + 0.01f * t * c.sp * (0.5f + hash(i, 3)))
                val y = 0.1f + 0.8f * hash(i, 2) + 0.02f * sin(t * 0.6f + i)
                val a = 0.25f + 0.5f * (0.5f + 0.5f * sin(t * (0.8f + hash(i, 5)) + i * 2.3f))
                c.dot(c.mx(x), c.my(y), 0.004f + 0.008f * hash(i, 4), a, mixc(sun, WHITE, 0.5f))
            }
        }
        21 -> {
            c.vig(0.55f + 0.3f * g, BLACK)
            c.fill(0.04f, warm)
            lampGlow(c, c.mx(0.7f), c.my(0.35f), warm, 0.8f)
        }
        22 -> {
            c.fill(0.12f + 0.2f * g, c.or(0xFF1B2F7A.toInt()))
            c.vig(0.4f, BLACK)
            c.glow(c.mx(0.15f), c.my(0.2f), 0.5f, 0.3f + 0.3f * g, moon)
        }
        23 -> {
            c.fill(0.08f + 0.15f * g, c.or(0xFFFF9A3C.toInt()))
            c.glow(c.mx(0.9f), c.my(0.1f), 1.6f, 0.2f + 0.3f * g, c.or(0xFFFFC46B.toInt()))
        }
        24 -> {
            c.vig(0.55f + 0.3f * g, BLACK)
            lampGlow(c, c.mx(0.12f), c.my(0.3f), warm)
            c.fill(0.04f, warm)
        }
        25 -> {
            val n = 14
            for (i in 0 until n) {
                val u = i / (n - 1f)
                val x = c.mx(u)
                val y = c.my(0.06f + 0.08f * sin(3.1416f * u))
                if (i > 0) {
                    val u0 = (i - 1) / (n - 1f)
                    c.seg(c.mx(u0), c.my(0.06f + 0.08f * sin(3.1416f * u0)), x, y, 0.003f, 0.5f, 0xFF222222.toInt())
                }
                val tw = 0.55f + 0.45f * sin(t * (1.5f + hash(i, 2)) * c.sp + i * 1.9f)
                val col = if (c.own) c.col else mixc(0xFFFFC46B.toInt(), RAINBOW[i % 6], 0.35f)
                c.glow(x, y, 0.09f, (0.3f + 0.6f * g) * tw, col)
                c.dot(x, y, 0.012f, 0.9f * tw, mixc(col, WHITE, 0.6f))
            }
        }
        26 -> {
            val frame = floor(t * 2.5f * c.sp).toInt()
            for (i in 0 until 34) {
                val k = i + frame * 37
                val a = (0.3f + 0.7f * hash(k, 3)) * (0.4f + g)
                val col = if (c.own) c.col else RAINBOW[i % 6]
                c.add(SpriteKind.SPARK, c.mx(hash(k, 1)), c.my(hash(k, 2)), 0.03f + 0.05f * hash(k, 4), 0.03f + 0.05f * hash(k, 4), 0f, a, col)
            }
        }
        27 -> {
            val sun = c.or(0xFFFF8A3C.toInt())
            c.fill(0.1f + 0.15f * g, sun)
            c.vig(0.3f, BLACK)
            beam(c, c.mx(0.0f), c.my(0.3f), 70f, 1.6f, 0.3f, 1.0f, g * 0.3f, sun)
            c.glow(c.mx(0.02f), c.my(0.3f), 0.7f, 0.5f, mixc(sun, WHITE, 0.4f))
        }
        else -> {
            val p = 0.5f + 0.5f * sin(t * 2.4f * c.sp)
            c.fill(0.08f + 0.2f * g * p, c.or(0xFFFF2020.toInt()))
            c.vig(0.3f + 0.4f * g * p, c.or(0xFFB00000.toInt()))
        }
    }
}

// ---------------------------------------------------------------- shields and domes

private fun dome(c: C, color: Int, pulse: Float) {
    val g = c.g
    val x = c.mx(0.5f)
    val y = c.my(0.9f)
    val d = 1.3f * c.e.h
    c.glow(x, y, d * 1.05f, (0.10f + 0.14f * g) * pulse, color)
    ringD(c, x, y, d, (0.5f + 0.4f * g) * pulse, color)
    ringD(c, x, y, d * 0.985f, 0.5f * pulse, mixc(color, WHITE, 0.5f))
    ringD(c, x, y, d * 1.02f, 0.3f * pulse, color)
    c.glow(x - 0.3f * d / ASP, y - 0.34f * d, d * 0.12f, 0.35f * pulse, WHITE)
    c.glow(x, y + d * 0.1f, d * 0.8f, 0.08f * pulse, color)
}

private fun cracks(c: C, cx: Float, cy: Float, r: Float, n: Int, prog: Float, color: Int) {
    for (i in 0 until n) {
        val a0 = hash(i, 11) * TAU
        var px = cx
        var py = cy
        for (s in 0 until 5) {
            if ((s + 1f) / 5f > prog) break
            val a = a0 + (hash(i * 7 + s, 12) - 0.5f) * 1.1f
            val l = r * (0.12f + 0.12f * hash(i * 7 + s, 13))
            val nx = px + cos(a) * l / ASP
            val ny = py + sin(a) * l
            c.seg(px, py, nx, ny, 0.004f, 0.9f, color)
            px = nx
            py = ny
        }
    }
}

private fun shield(c: C) {
    val g = c.g
    val t = c.t
    val pulse = 0.85f + 0.15f * sin(t * 2f * c.sp)
    when (c.style) {
        0 -> dome(c, c.or(0xFFFFC857.toInt()), pulse)
        1 -> dome(c, c.or(0xFF4FA8FF.toInt()), pulse)
        2 -> dome(c, c.or(0xFFB05CFF.toInt()), pulse)
        3 -> dome(c, c.or(0xFF3BE05A.toInt()), pulse)
        4 -> dome(c, c.or(0xFFFF4B3B.toInt()), pulse)
        5 -> dome(c, c.or(WHITE), 1f)
        6 -> dome(c, c.or(0xFF35F0FF.toInt()), 0.55f + 0.45f * sin(t * 4f * c.sp))
        7 -> {
            val col = c.or(0xFF35F0FF.toInt())
            dome(c, col, pulse)
            val cx = c.mx(0.5f)
            val cy = c.my(0.9f)
            val r = 0.65f * c.e.h
            for (i in 0 until 90) {
                val a = hash(i, 1) * 3.1416f + 3.1416f
                val rr = r * (0.2f + 0.78f * sqrt(hash(i, 2)))
                val x = cx + cos(a) * rr / ASP
                val y = cy + sin(a) * rr
                val wave = 0.5f + 0.5f * sin(t * 2f * c.sp - rr * 6f + hash(i, 3) * 3f)
                c.dot(x, y, 0.014f, 0.5f * wave * (0.4f + g), col)
            }
        }
        8 -> {
            val col = c.or(0xFFFF8A3C.toInt())
            val ramp = (c.lt / (if (c.e.durSec > 0f) c.e.durSec else 5f)).coerceIn(0f, 1f)
            dome(c, col, pulse)
            cracks(c, c.mx(0.5f), c.my(0.45f), 0.55f * c.e.h, 9, ramp, mixc(col, WHITE, 0.5f))
            c.glow(c.mx(0.5f), c.my(0.45f), 0.3f, 0.5f * ramp, mixc(col, WHITE, 0.6f))
        }
        9 -> {
            val col = c.or(0xFFFF8A3C.toInt())
            val ph = fract(t / (5f / c.sp))
            if (ph < 0.6f) {
                dome(c, col, pulse)
                cracks(c, c.mx(0.5f), c.my(0.45f), 0.55f * c.e.h, 9, ph / 0.6f, mixc(col, WHITE, 0.5f))
            } else {
                val q = (ph - 0.6f) / 0.4f
                c.glow(c.mx(0.5f), c.my(0.5f), 0.5f + 1.5f * q, (1f - q) * 0.7f, mixc(col, WHITE, 0.6f))
                for (i in 0 until 26) {
                    val a = hash(i, 1) * TAU
                    val dist = q * (0.2f + 0.45f * hash(i, 2))
                    val s = 0.02f + 0.035f * hash(i, 3)
                    c.block(c.mx(0.5f + cos(a) * dist / ASP), c.my(0.5f + sin(a) * dist), s, s * 0.6f, (1f - q) * 0.9f, col, q * 300f * hash(i, 4))
                }
            }
        }
        10 -> {
            val col = c.or(0xFFFF8A3C.toInt())
            val cx = c.mx(0.5f)
            val cy = c.my(0.5f)
            val pw = 0.8f * c.e.h
            val ph = 0.9f * c.e.h
            c.block(cx, cy, pw, ph, 0.12f + 0.1f * g, col)
            val edge = 0.8f * pulse
            c.block(cx, cy - ph / 2f, pw, 0.006f, edge, col)
            c.block(cx, cy + ph / 2f, pw, 0.006f, edge, col)
            c.block(cx - pw / 2f / ASP, cy, 0.006f, ph, edge, col)
            c.block(cx + pw / 2f / ASP, cy, 0.006f, ph, edge, col)
            c.glow(cx, cy, 1.4f, 0.1f * pulse, col)
            cracks(c, cx, cy, 0.5f * c.e.h, 8, 1f, mixc(col, WHITE, 0.4f))
            val q = fract(t * 0.7f * c.sp)
            for (k in 0 until 4) {
                val sy = c.my(0.2f + 0.2f * k)
                val sx = if (k % 2 == 0) 0f else 1f
                val ex = cx + (if (k % 2 == 0) -1f else 1f) * pw / 2f / ASP
                c.seg(sx + (ex - sx) * (q * 0.4f), sy, sx + (ex - sx) * q, sy + 0.1f * (k - 1.5f) * q, 0.005f, (1f - q) * 0.9f, col)
            }
        }
        11 -> {
            val col = c.or(0xFF4FA8FF.toInt())
            dome(c, col, pulse)
            val per = 2.2f / c.sp
            val cyc = floor(t / per).toInt()
            val q = fract(t / per)
            val a = 3.14f + 3.14f * hash(cyc, 7)
            val d = 0.65f * c.e.h
            val ix = c.mx(0.5f) + cos(a) * d / ASP
            val iy = c.my(0.9f) + sin(a) * d
            ringD(c, ix, iy, 0.05f + 0.5f * q, (1f - q) * 0.8f, mixc(col, WHITE, 0.5f))
            c.glow(ix, iy, 0.3f * (1f - q) + 0.05f, (1f - q), mixc(col, WHITE, 0.7f))
        }
        12 -> {
            val col = c.or(0xFFFFD54A.toInt())
            val x = c.mx(0.5f)
            val y = c.my(0.18f)
            ringD(c, x, y, 0.36f, 0.9f * pulse, col, 0.28f)
            ringD(c, x, y, 0.33f, 0.5f * pulse, mixc(col, WHITE, 0.5f), 0.28f)
            c.glow(x, y, 0.6f, 0.2f * pulse * (0.5f + g), col)
        }
        13 -> {
            val col = c.or(0xFFB05CFF.toInt())
            val x = c.mx(0.5f)
            val y = c.my(0.84f)
            ringD(c, x, y, 0.9f, 0.9f * pulse, col, 0.3f)
            ringD(c, x, y, 0.65f, 0.7f * pulse, col, 0.3f)
            ringD(c, x, y, 0.4f, 0.6f * pulse, mixc(col, WHITE, 0.4f), 0.3f)
            c.glow(x, y, 1.1f, 0.2f * (0.5f + g), col)
            for (i in 0 until 12) {
                val a = i * TAU / 12f + t * 0.5f * c.sp
                c.dot(x + cos(a) * 0.45f / ASP, y + sin(a) * 0.45f * 0.3f, 0.014f, 0.9f, mixc(col, WHITE, 0.6f))
            }
        }
        else -> {
            val col = c.or(0xFFFFC857.toInt())
            val x = c.mx(0.5f)
            val y = c.my(0.52f)
            val d = 0.85f * c.e.h
            c.glow(x, y, d * 1.1f, (0.1f + 0.15f * g) * pulse, col)
            ringD(c, x, y, d, (0.5f + 0.4f * g) * pulse, col)
            ringD(c, x, y, d * 0.98f, 0.4f * pulse, mixc(col, WHITE, 0.5f))
            c.glow(x - 0.3f * d / ASP, y - 0.34f * d, d * 0.12f, 0.35f * pulse, WHITE)
        }
    }
}

// ---------------------------------------------------------------- beacons and alarms

private fun spinBeam(c: C, x: Float, y: Float, a: Float, color: Int, rate: Float, phase: Float = 0f) {
    val dx = cos(c.t * rate * c.sp + phase)
    val right = max(0f, dx)
    val left = max(0f, -dx)
    beam(c, x, y, 90f, 1.4f, 0.12f, 0.55f, a * right, color)
    beam(c, x, y, -90f, 1.4f, 0.12f, 0.55f, a * left, color)
    c.glow(x, y, 0.35f, a * (0.7f + 0.5f * abs(dx)), mixc(color, WHITE, 0.3f))
    c.dot(x, y, 0.035f, 0.95f, mixc(color, WHITE, 0.5f))
}

/**
 * The street-light ray: a cone of light coming from the top, a pool of light where it lands, and a strong blink.
 * When the light is off the whole picture goes clearly darker, so the blink is obvious. The colour can be changed.
 */
private fun streetlight(c: C) {
    val g = c.g
    val t = c.t
    val col = c.or(0xFFFFC857.toInt())
    val step = floor(t * (7f + 9f * c.sp)).toInt()
    val level: Float = when (c.style) {
        // 0: a faulty lamp: irregular, fast on and off, sometimes half lit
        0, 5 -> { val h = hash(step, 7); if (h < 0.34f) 0f else if (h < 0.5f) 0.35f else 1f }
        // 1: a steady rhythm: on, off, on, off
        1 -> if (floor(t * 1.6f * c.sp).toInt() % 2 == 0) 1f else 0f
        // 2: a stutter: steady for a moment, then a burst of quick flickers
        2 -> { val ph = fract(t * 0.45f * c.sp); if (ph < 0.55f) 1f else if (hash(floor(t * 16f).toInt(), 3) < 0.5f) 0f else 1f }
        // 3: a slow fade in and out
        3 -> { val p = 0.5f + 0.5f * sin(t * 2.4f * c.sp); p * p * (3f - 2f * p) }
        // 4: no blink
        else -> 1f
    }
    val dark = (1f - level) * (0.32f + 0.4f * g)
    if (dark > 0.01f) {
        c.fill(dark, BLACK)
        c.vig(dark * 0.6f, BLACK)
    }
    val xs = if (c.style == 5) floatArrayOf(0.22f, 0.78f) else floatArrayOf(0.5f)
    for (u in xs) {
        val sx = c.mx(u)
        val top = c.my(0.0f)
        beam(c, sx, top, 0f, 1.15f, 0.10f, 0.8f, level * (0.10f + 0.2f * g), col, 12)
        c.glow(sx, c.my(0.97f), 0.95f, level * (0.22f + 0.4f * g), col)
        c.glow(sx, top, 0.5f, level * (0.3f + 0.4f * g), mixc(col, WHITE, 0.45f))
    }
}

private fun beacon(c: C) {
    val g = c.g
    val t = c.t
    val a = 0.35f + 0.5f * g
    when (c.style) {
        0 -> spinBeam(c, c.mx(0.5f), c.my(0.12f), a, c.or(0xFFFFA000.toInt()), 5f)
        1 -> spinBeam(c, c.mx(0.5f), c.my(0.12f), a, c.or(0xFFFF2A2A.toInt()), 5f)
        2 -> spinBeam(c, c.mx(0.5f), c.my(0.12f), a, c.or(0xFF2A6BFF.toInt()), 5f)
        3 -> {
            spinBeam(c, c.mx(0.3f), c.my(0.12f), a, if (c.own) c.col else 0xFFFF2A2A.toInt(), 6f)
            spinBeam(c, c.mx(0.7f), c.my(0.12f), a, if (c.own) c.col else 0xFF2A6BFF.toInt(), 6f, 3.1416f)
        }
        4 -> spinBeam(c, c.mx(0.5f), c.my(0.12f), a, c.or(0xFF2AE06A.toInt()), 5f)
        5 -> {
            val on = floor(t * 4f * c.sp).toInt() % 2
            val red = if (c.own) c.col else 0xFFFF2A2A.toInt()
            val blue = if (c.own) c.col else 0xFF2A6BFF.toInt()
            val s = 1.1f
            c.glow(c.mx(0.0f), c.my(0.0f), s, if (on == 0) a else 0.05f, red)
            c.glow(c.mx(1.0f), c.my(1.0f), s, if (on == 0) a else 0.05f, red)
            c.glow(c.mx(1.0f), c.my(0.0f), s, if (on == 1) a else 0.05f, blue)
            c.glow(c.mx(0.0f), c.my(1.0f), s, if (on == 1) a else 0.05f, blue)
        }
        6 -> {
            val col = c.or(0xFFFFA000.toInt())
            val p = 0.5f + 0.5f * sin(t * 3f * c.sp)
            c.glow(c.mx(0.5f), c.my(0.0f), 1.8f, (0.15f + 0.4f * g) * p, col)
            c.vig((0.2f + 0.4f * g) * p, col)
        }
        7 -> {
            val col = c.or(0xFFFF2A2A.toInt())
            val ang = 35f * sin(t * 2f * c.sp)
            beam(c, c.mx(0.5f), c.my(0.0f), ang, 1.3f, 0.15f, 0.8f, g * 0.35f, col)
            c.glow(c.mx(0.5f), c.my(0.02f), 0.4f, 0.8f, mixc(col, WHITE, 0.3f))
            c.vig(0.2f + 0.2f * g, BLACK)
        }
        else -> {
            val on = floor(t * 6f * c.sp).toInt() % 2
            val col = if (c.own) c.col else if (on == 0) 0xFFFF2A2A.toInt() else 0xFF2A6BFF.toInt()
            c.fill(0.08f + 0.14f * g, col)
            c.vig(0.3f + 0.3f * g, col)
        }
    }
}

// ---------------------------------------------------------------- sound bars and waves

private fun barH(c: C, i: Int, amp: Float): Float {
    val s = 0.5f + 0.5f * sin(c.t * (2.5f + hash(i, 1) * 5f) * c.sp + i * 1.7f)
    return 0.03f + amp * s * (0.45f + 0.55f * hash(i, 2))
}

private fun soundviz(c: C) {
    val g = c.g
    val t = c.t
    val amp = 0.15f + 0.4f * g
    val col = c.or(0xFFFF7A2E.toInt())
    when (c.style) {
        0, 1, 2 -> {
            val n = 28
            for (i in 0 until n) {
                val h = barH(c, i, amp)
                val x = c.mx((i + 0.5f) / n)
                when (c.style) {
                    0 -> c.block(x, c.my(1f) - h / 2f, 0.04f, h, 0.9f, col)
                    1 -> c.block(x, c.my(0.5f), 0.04f, h * 2f, 0.9f, col)
                    else -> c.block(x, c.my(0f) + h / 2f, 0.04f, h, 0.9f, col)
                }
            }
        }
        3 -> {
            for (w in 0 until 2) {
                val cc = if (w == 0) col else mixc(col, WHITE, 0.5f)
                var px = 0f
                var py = 0.5f
                for (k in 0..60) {
                    val u = k / 60f
                    val y = 0.5f + amp * 0.5f * sin(u * (9f + 4f * w) + t * (2f + w) * c.sp) * sin(u * 3.1416f)
                    if (k > 0) c.seg(c.mx(px), c.my(py), c.mx(u), c.my(y), 0.008f - 0.003f * w, 0.9f - 0.3f * w, cc)
                    px = u
                    py = y
                }
            }
        }
        4 -> {
            for (side in 0 until 2) {
                for (i in 0 until 14) {
                    val u = (i + 0.5f) / 14f
                    val env = 0.35f + 0.65f * (1f - abs(u - 0.5f) * 1.4f)
                    val h = barH(c, i + side * 40, amp * 1.6f) * env
                    val x = if (side == 0) 0.015f + 0.2f * u else 0.985f - 0.2f * u
                    c.block(c.mx(x), c.my(0.5f), 0.012f, h * 1.6f, 0.9f, col)
                }
            }
        }
        5 -> {
            val cx = c.mx(0.5f)
            val cy = c.my(0.5f)
            for (i in 0 until 48) {
                val a = i * TAU / 48f
                val r0 = 0.2f
                val r1 = r0 + barH(c, i, amp) * 0.8f
                c.seg(cx + cos(a) * r0 / ASP, cy + sin(a) * r0, cx + cos(a) * r1 / ASP, cy + sin(a) * r1, 0.009f, 0.9f, col)
            }
        }
        6 -> {
            val n = 20
            for (i in 0 until n) {
                val cnt = (barH(c, i, amp * 1.5f) / 0.045f).toInt().coerceIn(1, 10)
                for (k in 0 until cnt) c.dot(c.mx((i + 0.5f) / n), c.my(1f) - 0.035f - k * 0.045f, 0.03f, 0.9f, mixc(col, WHITE, k / 14f))
            }
        }
        7 -> {
            for (k in 0 until 4) {
                val q = fract(t * 0.4f * c.sp + k / 4f)
                ringD(c, c.mx(0.5f), c.my(0.5f), 0.1f + 1.4f * q, (1f - q) * 0.8f, col)
            }
            c.glow(c.mx(0.5f), c.my(0.5f), 0.25f, 0.6f, mixc(col, WHITE, 0.4f))
        }
        else -> {
            val beat = exp(-fract(t * 1.2f * c.sp) * 5f)
            ringD(c, c.mx(0.5f), c.my(0.5f), 0.5f + 0.15f * beat, 0.9f, col)
            ringD(c, c.mx(0.5f), c.my(0.5f), 0.46f + 0.2f * beat, 0.5f, mixc(col, WHITE, 0.5f))
            c.glow(c.mx(0.5f), c.my(0.5f), 0.9f, 0.15f + 0.4f * beat * g, col)
        }
    }
}

// ---------------------------------------------------------------- glow, mind and feelings

private fun aura(c: C) {
    val g = c.g
    val t = c.t
    val gold = c.or(0xFFFFC233.toInt())
    val cx = c.mx(0.5f)
    val cy = c.my(0.5f)
    when (c.style) {
        0 -> {
            val col = c.or(0xFFFFA726.toInt())
            val beat = exp(-fract(t * 0.9f * c.sp) * 5f)
            for (k in 0 until 3) {
                val q = fract(t * 0.5f * c.sp + k / 3f)
                ringD(c, cx, cy, 0.08f + 0.5f * q, (1f - q) * 0.9f, col)
            }
            c.glow(cx, cy, 0.25f + 0.15f * beat, 0.5f + 0.4f * beat, mixc(col, WHITE, 0.4f))
        }
        1 -> {
            val col = c.or(0xFFFF3B4B.toInt())
            val f = fract(t * 1.1f * c.sp)
            val beat = exp(-f * 7f) + 0.6f * exp(-abs(f - 0.3f) * 9f)
            c.glow(cx, cy, 0.35f + 0.3f * beat, 0.25f + 0.5f * beat * (0.5f + g), col)
            c.glow(cx, cy, 1.0f, 0.1f * (0.5f + beat), col)
        }
        2 -> {
            for (o in 0 until 2) {
                val sgn = if (o == 0) 1f else -1f
                for (i in 0 until 40) {
                    val a = i * TAU / 40f + t * 0.8f * c.sp * sgn
                    val x = cx + cos(a) * 0.32f
                    val y = cy + sin(a) * 0.1f + cos(a) * 0.07f * sgn
                    val front = 0.5f + 0.5f * sin(a)
                    c.dot(x, y, 0.008f + 0.012f * front, 0.4f + 0.5f * front, gold)
                    if (i % 4 == 0) c.glow(x, y, 0.05f, 0.4f * front, gold)
                }
            }
            c.glow(cx, cy, 0.9f, 0.08f + 0.1f * g, gold)
        }
        3 -> {
            val cols = intArrayOf(0xFFFFC233.toInt(), 0xFFB05CFF.toInt(), 0xFFFF8A3C.toInt(), 0xFF7AD0FF.toInt())
            for (i in 0 until 9) {
                val x = c.mx(0.5f + 0.42f * sin(t * (0.15f + 0.1f * hash(i, 1)) * c.sp + i * 1.9f))
                val y = c.my(0.5f + 0.38f * cos(t * (0.12f + 0.1f * hash(i, 2)) * c.sp + i * 2.7f))
                c.glow(x, y, 0.06f + 0.16f * hash(i, 3), 0.25f + 0.3f * g, if (c.own) c.col else cols[i % 4])
            }
        }
        4 -> fall(c, (20 + 60 * g).toInt(), SpriteKind.DROP, 0.02f, 0.045f, 0.1f, 0.28f, 0f, 0.01f, 0f, 0.6f, 1f, { _ -> gold })
        5 -> {
            val bx = c.mx(0.74f)
            val by = c.my(0.2f)
            c.add(SpriteKind.CLOUD, bx, by, 0.5f, 0.32f, 0f, 0.5f + 0.3f * g, c.or(0xFFE6D8FF.toInt()))
            c.glow(bx, by, 0.7f, 0.15f + 0.15f * g, c.or(0xFFB05CFF.toInt()))
            for (k in 0 until 3) c.dot(c.mx(0.63f - 0.05f * k), c.my(0.36f + 0.06f * k), 0.012f + 0.01f * (2 - k), 0.8f, c.or(0xFFE6D8FF.toInt()))
            for (i in 0 until 26) {
                val a = i * 0.55f + t * 1.4f * c.sp
                val r = 0.02f + 0.1f * (i / 26f)
                c.dot(bx + cos(a) * r * 1.3f / ASP, by + sin(a) * r * 0.9f, 0.008f, 0.8f, gold)
            }
        }
        6 -> {
            val col = c.or(0xFFB05CFF.toInt())
            val x = c.mx(0.62f + 0.01f * sin(t * 1.3f))
            val y = c.my(0.28f + 0.015f * cos(t * 1.1f))
            val p = 0.8f + 0.2f * sin(t * 2.5f * c.sp)
            c.glow(x, y, 0.35f * p, 0.35f + 0.3f * g, col)
            c.glow(x, y, 0.09f, 0.9f, mixc(col, WHITE, 0.6f))
            c.dot(x, y, 0.025f, 0.95f, mixc(col, WHITE, 0.8f))
        }
        7 -> {
            val x = c.mx(0.5f)
            val y = c.my(0.2f)
            ringD(c, x, y, 0.42f, 0.5f, gold, 0.35f)
            for (i in 0 until 10) {
                val a = i * TAU / 10f + t * 1.6f * c.sp
                val px = x + cos(a) * 0.21f / ASP
                val py = y + sin(a) * 0.21f * 0.35f
                c.glow(px, py, 0.07f, 0.7f, gold)
                c.dot(px, py, 0.012f, 0.95f, mixc(gold, WHITE, 0.6f))
            }
        }
        8 -> {
            val p = 0.5f + 0.5f * sin(t * 0.8f * c.sp)
            c.fill(0.03f + 0.12f * g * p, c.or(0xFFFFC46B.toInt()))
            c.glow(cx, cy, 0.8f + 0.3f * p, 0.12f + 0.2f * g * p, c.or(0xFFFFC46B.toInt()))
        }
        9 -> {
            val col = c.or(0xFFFF8A3C.toInt())
            val fl = hash(floor(t * 10f).toInt(), 4)
            c.vig(0.2f + 0.5f * g * (0.4f + 0.6f * fl), col)
            for (i in 0 until 14) {
                val k = i + floor(t * 6f).toInt() * 17
                c.dot(c.mx(hash(k, 1)), c.my(hash(k, 2)), 0.01f, 0.8f * hash(k, 3), mixc(col, WHITE, 0.4f))
            }
        }
        10 -> fall(c, (20 + 70 * g).toInt(), SpriteKind.DOT, 0.006f, 0.016f, 0.05f, 0.15f, 0f, 0.02f, 0f, 0.5f, 1f, { _ -> gold }, up = true)
        else -> fall(c, (8 + 14 * g).toInt(), SpriteKind.WISP, 0.12f, 0.24f, 0.04f, 0.1f, 0f, 0.03f, 0f, 0.12f, 0.3f, { _ -> c.or(WHITE) }, up = true)
    }
}

// ---------------------------------------------------------------- beat and rhythm

private fun beatPeriod(e: Effect): Float = 60f / (60f + 120f * e.speed)

private fun beat(c: C) {
    val g = c.g
    val per = beatPeriod(c.e)
    val idx = floor(c.lt / per).toInt()
    val ph = fract(c.lt / per)
    val pulse = exp(-ph * 7f)
    when (c.style) {
        0 -> c.fill(g * 0.8f * pulse, c.or(WHITE))
        4 -> c.vig((0.2f + 0.6f * g) * pulse, c.or(BLACK))
        5 -> c.fill(0.55f * g * pulse, if (c.own) c.col else RAINBOW[idx % 6])
        6 -> {
            ringD(c, c.mx(0.5f), c.my(0.5f), 0.1f + 1.1f * ph, (1f - ph) * 0.9f, c.or(WHITE))
            c.glow(c.mx(0.5f), c.my(0.5f), 0.4f + 0.5f * pulse, 0.5f * pulse * (0.4f + g), c.or(WHITE))
        }
        7 -> if (idx % 2 == 0) c.fill(g * 0.9f * pulse, c.or(WHITE))
        8 -> c.glow(c.mx(0.5f), c.my(0.5f), 0.6f + 0.6f * pulse, (0.15f + 0.6f * g) * (0.3f + 0.7f * pulse), c.or(0xFFFFE9A8.toInt()))
        9 -> {
            val col = c.or(0xFFFF7A2E.toInt())
            for (i in 0 until 24) {
                val h = 0.04f + (0.1f + 0.35f * g) * pulse * (0.3f + 0.7f * hash(i, idx))
                c.block(c.mx((i + 0.5f) / 24f), c.my(1f) - h / 2f, 0.045f, h, 0.9f, col)
            }
        }
        10 -> c.fill(g * 0.4f * pulse, c.or(WHITE))
        else -> Unit
    }
}

// ---------------------------------------------------------------- blur plans

/** One copy of the picture: moved by [dx], [dy] (shares of the width and height), scaled by [zoom] and turned by [rot] degrees. */
class BlurSample(val dx: Float, val dy: Float, val zoom: Float, val rot: Float)

/** Copies of the picture that are averaged together (that is the blur), shown only inside the box l,t,r,b (0..1 of the frame). */
class BlurLayer(val samples: List<BlurSample>, val l: Float = 0f, val t: Float = 0f, val r: Float = 1f, val b: Float = 1f) {
    val whole: Boolean get() = l <= 0f && t <= 0f && r >= 1f && b >= 1f
}

class BlurPlan(val layers: List<BlurLayer>)

private fun blurSpot(r: Float, n: Int, turn: Float = 0.4f): List<BlurSample> {
    val z = 1f + r * 2.2f
    val out = ArrayList<BlurSample>()
    out.add(BlurSample(0f, 0f, z, 0f))
    for (k in 0 until n) {
        val a = k * TAU / n + turn
        out.add(BlurSample(cos(a) * r, sin(a) * r * ASP, z, 0f))
    }
    return out
}

private fun blurLine(angDeg: Float, len: Float, n: Int): List<BlurSample> {
    val a = angDeg * 0.017453f
    val z = 1f + len * (abs(cos(a)) + abs(sin(a)) * ASP) * 0.55f + 0.01f
    return List(n) { k ->
        val u = k / (n - 1f) - 0.5f
        BlurSample(cos(a) * len * u, sin(a) * len * u * ASP, z, 0f)
    }
}

private fun blurZoom(zz: Float, n: Int): List<BlurSample> =
    List(n) { k -> BlurSample(0f, 0f, 1f + zz * (k / (n - 1f)), 0f) }

private fun blurSpin(deg: Float, n: Int): List<BlurSample> {
    val z = 1f + deg * 0.0175f * 0.95f + 0.02f
    return List(n) { k -> BlurSample(0f, 0f, z, deg * (k / (n - 1f) - 0.5f)) }
}

private fun blurSame(samples: List<BlurSample>, z: Float): List<BlurSample> = samples.map { BlurSample(it.dx, it.dy, z, it.rot) }

private fun buildBlur(e: Effect, t: Float): BlurPlan {
    val g = e.intensity
    val lt = max(0f, t - e.startSec)
    val ramp = (lt / (if (e.durSec > 0f) e.durSec else 4f)).coerceIn(0f, 1f)
    val frame = floor(t * 24f).toInt()
    fun one(l: List<BlurSample>) = BlurPlan(listOf(BlurLayer(l)))
    return when (e.style) {
        0 -> one(blurSpot(0.003f + 0.012f * g, 6))
        1 -> one(blurSpot(0.008f + 0.03f * g, 8))
        2 -> one(blurLine(0f, 0.01f + 0.07f * g, 8))
        3 -> one(blurLine(90f, 0.01f + 0.07f * g, 8))
        4 -> one(blurLine(35f, 0.01f + 0.07f * g, 8))
        5 -> one(blurZoom(0.02f + 0.16f * g, 8))
        6 -> one(blurSpin(2f + 16f * g, 8))
        7 -> {
            val r = 0.004f + 0.022f * g
            one(List(6) { k -> BlurSample((hash(frame, k) - 0.5f) * 2f * r, (hash(frame, k + 9) - 0.5f) * 2f * r * ASP, 1f + r * 2.2f, 0f) })
        }
        8 -> one(blurSpot((0.002f + 0.02f * g) * (0.15f + 0.85f * abs(sin(t * 1.5f * (0.4f + e.speed * 1.6f)))), 6))
        9 -> {
            val r = 0.012f + 0.03f * g
            val strong = blurSpot(r, 6)
            val z = strong[0].zoom
            BlurPlan(listOf(
                BlurLayer(strong),
                BlurLayer(blurSame(blurSpot(r * 0.5f, 5), z), 0f, 0.24f, 1f, 0.76f),
                BlurLayer(listOf(BlurSample(0f, 0f, z, 0f)), 0f, 0.38f, 1f, 0.62f)
            ))
        }
        10 -> {
            val r = 0.012f + 0.03f * g
            val strong = blurSpot(r, 6)
            val z = strong[0].zoom
            BlurPlan(listOf(
                BlurLayer(strong),
                BlurLayer(blurSame(blurSpot(r * 0.5f, 5), z), 0.08f, 0.08f, 0.92f, 0.92f),
                BlurLayer(listOf(BlurSample(0f, 0f, z, 0f)), 0.2f, 0.16f, 0.8f, 0.84f)
            ))
        }
        11 -> {
            val r = 0.012f + 0.03f * g
            val strong = blurSpot(r, 6)
            val z = strong[0].zoom
            BlurPlan(listOf(
                BlurLayer(strong),
                BlurLayer(blurSame(blurSpot(r * 0.5f, 5), z), 0.22f, 0f, 0.78f, 1f),
                BlurLayer(listOf(BlurSample(0f, 0f, z, 0f)), 0.34f, 0f, 0.66f, 1f)
            ))
        }
        12 -> one(blurSpot((0.004f + 0.035f * g) * (1f - ramp) + 0.0005f, 7))
        13 -> one(blurSpot((0.004f + 0.035f * g) * ramp + 0.0005f, 7))
        14 -> {
            val r = (0.006f + 0.03f * g) * (0.5f + 0.5f * sin(t * 1.2f * (0.4f + e.speed * 1.6f)))
            val z = 1f + abs(r) * 2.2f
            one(listOf(BlurSample(-r, 0f, z, 0f), BlurSample(r, 0f, z, 0f)))
        }
        else -> {
            val r = 0.006f + 0.025f * g
            val a = t * 2.2f * (0.4f + e.speed * 1.6f)
            val z = 1f + r * 2.6f
            one(List(6) { k -> BlurSample(cos(a + k * 0.5f) * r * (k / 5f), sin(a + k * 0.5f) * r * ASP * (k / 5f), z, 0f) })
        }
    }
}

// ---------------------------------------------------------------- colour filters (3 x 3 matrix, then an offset, as 12 numbers)

private val ID12 = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f)

private fun lumaMap(r0: Float, g0: Float, b0: Float, r1: Float, g1: Float, b1: Float): FloatArray = floatArrayOf(
    (r1 - r0) * 0.299f, (r1 - r0) * 0.587f, (r1 - r0) * 0.114f,
    (g1 - g0) * 0.299f, (g1 - g0) * 0.587f, (g1 - g0) * 0.114f,
    (b1 - b0) * 0.299f, (b1 - b0) * 0.587f, (b1 - b0) * 0.114f,
    r0, g0, b0
)

private fun satMat(c: Float, s: Float): FloatArray {
    val lr = 0.299f
    val lg = 0.587f
    val lb = 0.114f
    val o = 0.5f * (1f - c)
    return floatArrayOf(
        c * (lr + s * (1f - lr)), c * lg * (1f - s), c * lb * (1f - s),
        c * lr * (1f - s), c * (lg + s * (1f - lg)), c * lb * (1f - s),
        c * lr * (1f - s), c * lg * (1f - s), c * (lb + s * (1f - lb)),
        o, o, o
    )
}

private fun filterBase(style: Int): FloatArray = when (style) {
    0 -> floatArrayOf(-1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, -1f, 1f, 1f, 1f)
    1 -> lumaMap(0f, 0f, 0f, 1f, 1f, 1f)
    2 -> lumaMap(-0.45f, -0.45f, -0.45f, 1.45f, 1.45f, 1.45f)
    3 -> lumaMap(0.12f, 0.12f, 0.12f, 0.9f, 0.9f, 0.9f)
    4 -> floatArrayOf(0.393f, 0.769f, 0.189f, 0.349f, 0.686f, 0.168f, 0.272f, 0.534f, 0.131f, 0f, 0f, 0f)
    5 -> lumaMap(0f, 0.04f, 0f, 0.2f, 1.25f, 0.2f)
    6 -> lumaMap(-0.3f, -1.4f, 0.8f, 2.2f, 1.6f, -0.8f)
    7 -> lumaMap(0.9f, 0.97f, 1f, 0.02f, 0.06f, 0.15f)
    8 -> floatArrayOf(0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f)
    9 -> lumaMap(0f, 0f, 0f, 1.3f, 0.05f, 0.05f)
    10 -> lumaMap(0.02f, 0.12f, 0.3f, 0.8f, 0.93f, 1f)
    11 -> lumaMap(0.2f, 0f, 0.4f, 1f, 0.6f, 0.2f)
    12 -> lumaMap(0f, 0.2f, 0.3f, 1f, 0.7f, 0.35f)
    13 -> lumaMap(0.1f, 0.1f, 0.5f, 1f, 0.45f, 0.75f)
    14 -> lumaMap(0f, 0.25f, 0.1f, 1f, 0.95f, 0.3f)
    15 -> lumaMap(0f, 0f, 0f, 1f, 0.12f, 0.12f)
    16 -> lumaMap(0.05f, 0.1f, 0.35f, 1f, 0.8f, 0.3f)
    17 -> floatArrayOf(0.9f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1.15f, 0f, 0.02f, 0.04f)
    18 -> floatArrayOf(1.12f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0.82f, 0.04f, 0.02f, 0f)
    19 -> satMat(1f, 1.6f)
    20 -> floatArrayOf(0.8f, 0f, 0f, 0f, 0.8f, 0f, 0f, 0f, 0.8f, 0.12f, 0.12f, 0.12f)
    21 -> satMat(1.25f, 0.45f)
    22 -> floatArrayOf(1.15f, 0f, 0f, 0f, 1f, 0.05f, 0.1f, 0f, 0.75f, -0.04f, 0.02f, 0.1f)
    23 -> floatArrayOf(0.5f, 0f, 0f, 0f, 0.55f, 0f, 0f, 0f, 0.75f, 0f, 0f, 0.03f)
    24 -> floatArrayOf(1.25f, 0f, 0f, 0f, 1.25f, 0f, 0f, 0f, 1.25f, 0.12f, 0.12f, 0.12f)
    25 -> floatArrayOf(1.1f, 0.1f, 0f, 0f, 1f, 0.05f, 0f, 0f, 0.7f, 0.04f, 0.03f, -0.02f)
    26 -> floatArrayOf(0.85f, 0f, 0f, 0f, 1.1f, 0f, 0f, 0f, 0.85f, 0f, 0.03f, 0f)
    else -> floatArrayOf(1.1f, 0f, 0.05f, 0f, 0.95f, 0.05f, 0.05f, 0f, 1.05f, 0.05f, 0f, 0.06f)
}

private fun filterFor(e: Effect): FloatArray {
    val m = filterBase(e.style)
    val k = (e.intensity * 2f).coerceIn(0f, 1f)
    return FloatArray(12) { i -> ID12[i] + k * (m[i] - ID12[i]) }
}

/** Does [a] after [b]. */
private fun after12(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(12)
    for (r in 0 until 3) {
        for (c in 0 until 3) out[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c]
        out[9 + r] = a[r * 3] * b[9] + a[r * 3 + 1] * b[10] + a[r * 3 + 2] * b[11] + a[9 + r]
    }
    return out
}

object EffectBank {
    /** True when this effect's pieces come from here (new effects, and the old ones whenever a look other than the first is chosen). */
    fun handles(e: Effect): Boolean = when (e.type) {
        EffectType.SNOW, EffectType.RAIN, EffectType.LEAVES, EffectType.PETALS, EffectType.SMOKE, EffectType.FOG,
        EffectType.EMBERS, EffectType.DUST, EffectType.BIRDS, EffectType.BUBBLES -> e.style != 0
        EffectType.LIGHTS, EffectType.GLITCH, EffectType.FILMFX, EffectType.GRADE, EffectType.TEXTURE, EffectType.FRAMES,
        EffectType.HUD, EffectType.ENERGY, EffectType.SPARKLE, EffectType.FIRE, EffectType.SPACE, EffectType.WIND,
        EffectType.LIGHTNING, EffectType.WATER, EffectType.MOOD, EffectType.ROOM, EffectType.SHIELD, EffectType.BEACON,
        EffectType.SOUNDVIZ, EffectType.AURA, EffectType.BEAT, EffectType.BLUR, EffectType.FILTER, EffectType.STREETLIGHT -> true
        else -> false
    }

    fun sprites(e: Effect, t: Float, out: MutableList<Sprite>) {
        val c = C(e, t, out)
        when (e.type) {
            EffectType.SNOW -> snow(c)
            EffectType.RAIN -> rain(c)
            EffectType.LEAVES -> leaves(c)
            EffectType.PETALS -> petals(c)
            EffectType.SMOKE -> smoke(c)
            EffectType.FOG -> fog(c)
            EffectType.EMBERS -> embers(c)
            EffectType.DUST -> dust(c)
            EffectType.BIRDS -> flying(c)
            EffectType.BUBBLES -> bubbles(c)
            EffectType.LIGHTS -> lights(c)
            EffectType.GLITCH -> glitch(c)
            EffectType.FILMFX -> filmfx(c)
            EffectType.GRADE -> grade(c)
            EffectType.TEXTURE -> texture(c)
            EffectType.FRAMES -> frames(c)
            EffectType.HUD -> hud(c)
            EffectType.ENERGY -> energy(c)
            EffectType.SPARKLE -> sparkle(c)
            EffectType.FIRE -> fire(c)
            EffectType.SPACE -> space(c)
            EffectType.WIND -> wind(c)
            EffectType.LIGHTNING -> lightning(c)
            EffectType.WATER -> water(c)
            EffectType.MOOD -> mood(c)
            EffectType.ROOM -> room(c)
            EffectType.SHIELD -> shield(c)
            EffectType.BEACON -> beacon(c)
            EffectType.SOUNDVIZ -> soundviz(c)
            EffectType.AURA -> aura(c)
            EffectType.BEAT -> beat(c)
            EffectType.STREETLIGHT -> streetlight(c)
            else -> Unit
        }
    }

    /** The camera move of the beat effects: it keeps a steady beat (60 to 180 beats a minute, set by Speed). */
    fun beatCamera(e: Effect, t: Float): Triple<Float, Float, Float> {
        val g = e.intensity
        val per = beatPeriod(e)
        val lt = max(0f, t - e.startSec)
        val pulse = exp(-fract(lt / per) * 6f)
        return when (e.style) {
            1 -> Triple(0f, 0f, 1f + (0.02f + 0.1f * g) * pulse)
            2 -> {
                val a = 0.005f + 0.02f * g
                Triple(a * pulse * sin(lt * 90f), a * pulse * cos(lt * 77f), 1f + a * 2f)
            }
            3 -> {
                val a = 0.01f + 0.05f * g
                Triple(0f, -a * pulse, 1f + a * 1.5f)
            }
            10 -> Triple(0f, 0f, 1f + (0.02f + 0.08f * g) * pulse)
            11 -> {
                val a = 0.02f + 0.04f * g
                Triple(a * sin(lt / (per * 4f) * TAU), 0f, 1f + a * 1.6f)
            }
            else -> Triple(0f, 0f, 1f)
        }
    }

    /** How the picture is blurred right now (copies of the picture that are averaged), or null if no blur effect is active. */
    fun blurPlan(effects: List<Effect>, t: Float): BlurPlan? {
        val e = effects.lastOrNull { it.type == EffectType.BLUR && t >= it.startSec && (it.durSec <= 0f || t <= it.startSec + it.durSec) } ?: return null
        return buildBlur(e, t)
    }

    /** All colour filters active now joined into one 3 x 3 matrix and offset (12 numbers), or null if there are none. */
    fun filterOf(effects: List<Effect>, t: Float): FloatArray? {
        var out: FloatArray? = null
        for (e in effects) {
            if (e.type != EffectType.FILTER) continue
            if (t < e.startSec || (e.durSec > 0f && t > e.startSec + e.durSec)) continue
            val f = filterFor(e)
            out = if (out == null) f else after12(f, out)
        }
        return out
    }

    /** Camera moves: (move sideways, move up/down, zoom), as shares of the frame. */
    fun camera(e: Effect, t: Float): Triple<Float, Float, Float> {
        val g = e.intensity
        val k = 0.5f + 1.5f * e.speed
        val lt = max(0f, t - e.startSec)
        val ramp = (lt / (if (e.durSec > 0f) e.durSec else 6f)).coerceIn(0f, 1f)
        return when (e.style) {
            0 -> {
                val a = 0.004f + 0.012f * g
                Triple(a * (sin(t * 1.3f * k) + 0.6f * sin(t * 2.9f * k + 1f)), a * (sin(t * 1.7f * k + 0.5f) + 0.6f * sin(t * 3.3f * k)), 1f + a * 3f)
            }
            1 -> {
                val a = 0.002f + 0.004f * g
                Triple(a * (sin(t * 21f * k) + 0.5f * sin(t * 37f)), a * (sin(t * 23f * k + 1f) + 0.5f * sin(t * 41f)), 1f + a * 3f)
            }
            2 -> {
                val period = 2.2f / (0.5f + e.speed * 1.5f)
                val ph = t % period
                val amp = 0.02f + 0.06f * g
                val decay = exp(-ph * 7f)
                Triple(amp * decay * sin(ph * 70f), amp * decay * cos(ph * 61f), 1f + amp * 3f)
            }
            3 -> Triple(0f, 0f, 1f + (0.04f + 0.25f * g) * ramp)
            4 -> Triple(0f, 0f, 1f + (0.04f + 0.25f * g) * (1f - ramp))
            5 -> {
                val period = 3f / (0.5f + e.speed * 1.5f)
                val local = t % period
                if (local < 0.35f) {
                    val dx = (0.1f + 0.3f * g) * sin(local / 0.35f * 3.1416f)
                    Triple(dx, 0f, 1f + abs(dx) * 2f)
                } else Triple(0f, 0f, 1f)
            }
            6 -> Triple(0f, 0f, 1f + (0.05f + 0.2f * g) * (0.5f - 0.5f * cos(t * 0.9f * k)))
            7 -> {
                val a = 0.01f + 0.03f * g
                Triple(a * sin(t * 0.5f * k), a * 0.6f * cos(t * 0.4f * k), 1f + a * 2.5f)
            }
            8 -> {
                val amp = 0.01f + 0.03f * g
                Triple(amp * (sin(t * 16f) + 0.5f * sin(t * 37f + 1f)), amp * (sin(t * 19f + 0.4f) + 0.5f * sin(t * 41f)), 1f + amp * 2.5f)
            }
            else -> Triple(0f, 0f, 1f)
        }
    }
}
