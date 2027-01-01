package com.loloapps.flowedit

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

enum class EffectType(val label: String, val defaultColor: Int, val group: String) {
    SNOW("Snow and snowflakes", 0xFFFFFFFF.toInt(), "Weather"),
    RAIN("Rain", 0xFFCFE3FF.toInt(), "Weather"),
    STORM("Storm", 0xFFCFE3FF.toInt(), "Weather"),
    BLIZZARD("Blizzard", 0xFFFFFFFF.toInt(), "Weather"),
    FOG("Fog", 0xFFE8EEF5.toInt(), "Weather"),
    LEAVES("Falling leaves", 0xFFD9822B.toInt(), "Weather"),
    DUST("Dust", 0xFFFFE6B0.toInt(), "Sparkle and fire"),
    EMBERS("Embers", 0xFFFF8A1E.toInt(), "Sparkle and fire"),
    SPARKS("Sparks", 0xFFFFC04D.toInt(), "Sparkle and fire"),
    FIREFLIES("Fireflies", 0xFFD8FF6A.toInt(), "Sparkle and fire"),
    STARS("Twinkling stars", 0xFFFFFFFF.toInt(), "Sparkle and fire"),
    BUBBLES("Bubbles", 0xFFBFE8FF.toInt(), "Sparkle and fire"),
    CONFETTI("Confetti", 0xFFFFFFFF.toInt(), "Sparkle and fire"),
    FILM("Old film", 0xFFFFFFFF.toInt(), "Looks"),
    VIGNETTE("Dark vignette", 0xFF000000.toInt(), "Looks"),
    GLOW("Soft glow", 0xFFFFD27A.toInt(), "Looks"),
    TINT("Colour wash", 0xFF3A6BFF.toInt(), "Looks"),
    FLICKER("Candle flicker", 0xFF000000.toInt(), "Looks"),
    TV_LINES("TV lines", 0xFFFFFFFF.toInt(), "Looks"),
    GLITCH_LINES("Glitch lines", 0xFFFFFFFF.toInt(), "Looks"),
    SHAKE("Shake", 0xFFFFFFFF.toInt(), "Movement"),
    QUAKE("Earthquake", 0xFFFFFFFF.toInt(), "Movement"),
    PULSE("Heartbeat zoom", 0xFFFFFFFF.toInt(), "Movement"),
    SWAY("Sway", 0xFFFFFFFF.toInt(), "Movement"),
    FLASH("Flash", 0xFFFFFFFF.toInt(), "Movement"),
    STROBE("Strobe", 0xFFFFFFFF.toInt(), "Movement"),
    PETALS("Falling petals", 0xFFFFB7D0.toInt(), "Weather"),
    GENTLE_SNOW("Gentle snow", 0xFFFFFFFF.toInt(), "Weather"),
    DRIZZLE("Drizzle", 0xFFDDEBFF.toInt(), "Weather"),
    CLOUDS("Drifting clouds", 0xFFFFFFFF.toInt(), "Weather"),
    SMOKE("Smoke", 0xFFB8B8B8.toInt(), "Weather"),
    SHOOTING_STARS("Shooting stars", 0xFFFFFFFF.toInt(), "Sparkle and fire"),
    GOLD_DUST("Gold dust", 0xFFFFD466.toInt(), "Sparkle and fire"),
    BOKEH("Bokeh lights", 0xFFFFE9B0.toInt(), "Sparkle and fire"),
    FIREWORKS("Fireworks", 0xFFFFD27A.toInt(), "Sparkle and fire"),
    LIGHT_LEAK("Light leak", 0xFFFF9A3C.toInt(), "Looks"),
    FILM_BURN("Film burn", 0xFFFF7A1A.toInt(), "Looks"),
    ALERT("Red alert", 0xFFFF1A1A.toInt(), "Looks"),
    CINEMA("Cinema bars", 0xFF000000.toInt(), "Looks"),
    BIRDS("Flying birds", 0xFF111111.toInt(), "Weather"),
    ASH("Falling ash", 0xFFB5B0A8.toInt(), "Weather"),
    SUN_RAYS("Sun rays", 0xFFFFE9A8.toInt(), "Looks"),
    SUN_GLARE("Sun glare", 0xFFFFE2A0.toInt(), "Looks"),
    SHAKY_EDGE("Shaky white edge", 0xFFFFFFFF.toInt(), "Looks"),
    WHITE_EDGE("Soft white glow edge", 0xFFFFFFFF.toInt(), "Looks"),
    BROKEN_SCREEN("Broken screen", 0xFFFFFFFF.toInt(), "Looks"),
    REC_FRAME("Camera REC frame", 0xFFFFFFFF.toInt(), "Looks"),
    NIGHT_TINT("Night blue tint", 0xFF1B2F7A.toInt(), "Looks"),
    SEPIA("Sepia old photo", 0xFF8C5A2B.toInt(), "Looks"),
    WOBBLE("Wobble box", 0xFFFFFFFF.toInt(), "Movement"),
    AUDIO_WAVE("Sound wave", 0xFFFFC233.toInt(), "Looks"),
    RUSH_EDGES("Rush edges", 0xFFFFFFFF.toInt(), "Looks"),
    FEAR_EDGES("Fear edges", 0xFFFFFFFF.toInt(), "Looks"),
    SNOW_BREEZE("Snow breeze", 0xFFFFFFFF.toInt(), "Weather"),
    SMOKE_DRIFT("Smoke breeze", 0xFFB8B8B8.toInt(), "Weather"),
    BOUNCE("Bounce", 0xFFFFFFFF.toInt(), "Movement"),
    FLOAT("Float", 0xFFFFFFFF.toInt(), "Movement"),
    JOLT("Jolt", 0xFFFFFFFF.toInt(), "Movement"),
    PUNCH("Punch zoom", 0xFFFFFFFF.toInt(), "Movement"),
    LIGHTS("Light and flares", 0xFFFFFFFF.toInt(), "Light"),
    GLITCH("Glitch and signal", 0xFFFFFFFF.toInt(), "Glitch"),
    FILMFX("Film and retro", 0xFFFFFFFF.toInt(), "Film and colour"),
    GRADE("Colour looks", 0xFFFFB060.toInt(), "Film and colour"),
    TEXTURE("Textures", 0xFFE9DDBF.toInt(), "Film and colour"),
    FRAMES("Frames and bars", 0xFFFFFFFF.toInt(), "Frames"),
    HUD("HUD and tech", 0xFF35F0FF.toInt(), "HUD and tech"),
    ENERGY("Energy and magic", 0xFF4FA8FF.toInt(), "Energy and magic"),
    CAMERA("Camera moves", 0xFFFFFFFF.toInt(), "Movement"),
    SPARKLE("Sparkles and particles", 0xFFFFE9A8.toInt(), "Sparkle and fire"),
    FIRE("Fire and heat", 0xFFFF8A1E.toInt(), "Sparkle and fire"),
    SPACE("Space", 0xFFFFFFFF.toInt(), "Sparkle and fire"),
    WIND("Wind and airflow", 0xFFFFFFFF.toInt(), "Weather"),
    LIGHTNING("Lightning", 0xFFFFFFFF.toInt(), "Weather"),
    WATER("Water and ocean", 0xFFBFE8FF.toInt(), "Weather"),
    MOOD("Mood and atmosphere", 0xFFFFFFFF.toInt(), "Looks"),
    ROOM("Lamps and room light", 0xFFFFC46B.toInt(), "Light"),
    SHIELD("Shields and domes", 0xFFFFC857.toInt(), "Energy and magic"),
    BEACON("Beacons and alarms", 0xFFFFA000.toInt(), "Light"),
    SOUNDVIZ("Sound bars and waves", 0xFFFF7A2E.toInt(), "HUD and tech"),
    AURA("Glow, mind and feelings", 0xFFFFC233.toInt(), "Energy and magic"),
    BLUR("Blur and focus", 0xFFFFFFFF.toInt(), "Film and colour"),
    FILTER("Colour filters", 0xFFFFFFFF.toInt(), "Film and colour"),
    BEAT("Beat and rhythm", 0xFFFFFFFF.toInt(), "Movement"),
    STREETLIGHT("Street-light ray (blinking)", 0xFFFFC857.toInt(), "Light")
}

/**
 * One overlay effect on a scene. [x], [y] is the centre of its box and [w], [h] its size, all as a share of the frame.
 * [colour] 0 means the effect's own colour. [durSec] 0 means "for the whole scene".
 */
data class Effect(
    val id: Long,
    val type: EffectType,
    val intensity: Float = 0.5f,
    val speed: Float = 0.5f,
    val colour: Int = 0,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val w: Float = 1f,
    val h: Float = 1f,
    val startSec: Float = 0f,
    val durSec: Float = 0f,
    /** A line drawn with a finger: x0,y0,x1,y1,... (0..1 of the picture). If not empty, the effect only shows near this line. */
    val brush: List<Float> = emptyList(),
    /** How wide the drawn line is, as a share of the picture height. */
    val brushW: Float = 0.12f,
    /** Turns the box, in degrees (-45..45). */
    val rot: Float = 0f,
    /** Leans the box left/right and up/down (-1..1). */
    val skx: Float = 0f,
    val sky: Float = 0f,
    /** Which look of the effect (0 = the first one). The names are in [EffectCatalog]. */
    val style: Int = 0,
    /** Which way the wind pushes (-1 = left, 1 = right). */
    val lean: Float = 0f,
    /** A sound that plays when the effect starts. */
    val sound: SoundRef? = null,
    val soundVol: Float = 0.7f,
    /** Repeat the sound (built-in sounds only) for as long as the effect lasts. */
    val soundLoop: Boolean = false
) {
    /** Moves a point made for the straight box into the turned and leaned box. */
    fun warpX(px: Float, py: Float): Float = warp(px, py, true)
    fun warpY(px: Float, py: Float): Float = warp(px, py, false)
    private fun warp(px: Float, py: Float, wantX: Boolean): Float {
        if (rot == 0f && skx == 0f && sky == 0f) return if (wantX) px else py
        val a = 16f / 9f
        var lx = (px - x) * a
        var ly = py - y
        val sx = lx + skx * 0.6f * ly
        val sy = ly + sky * 0.6f * lx
        val r = rot * 0.0174533f
        val c = kotlin.math.cos(r); val sn = kotlin.math.sin(r)
        lx = sx * c - sy * sn
        ly = sx * sn + sy * c
        return if (wantX) x + lx / a else y + ly
    }

    /** The four corners of the box as x0,y0,x1,y1,... (0..1 of the picture). */
    fun corners(): FloatArray {
        val l = x - w / 2f; val r = x + w / 2f; val t = y - h / 2f; val b = y + h / 2f
        val xs = floatArrayOf(l, r, r, l); val ys = floatArrayOf(t, t, b, b)
        val out = FloatArray(8)
        for (k in 0 until 4) { out[k * 2] = warpX(xs[k], ys[k]); out[k * 2 + 1] = warpY(xs[k], ys[k]) }
        return out
    }

    val tint: Int get() = if (colour == 0) type.defaultColor else colour

    /** True if the effect was limited to a drawn line or a smaller box. */
    val areaLimited: Boolean get() = brush.isNotEmpty() || w < 0.97f || h < 0.97f

    /** True if something at (fx, fy) (0..1 of the picture) may show the effect. */
    fun inBrush(fx: Float, fy: Float): Boolean {
        val n = brush.size / 2
        if (n == 0) return true
        val r = brushW / 2f
        val r2 = r * r
        val aspect = 16f / 9f
        val px = fx * aspect
        if (n == 1) { val dx = px - brush[0] * aspect; val dy = fy - brush[1]; return dx * dx + dy * dy <= r2 }
        for (k in 0 until n - 1) {
            val ax = brush[k * 2] * aspect; val ay = brush[k * 2 + 1]
            val bx = brush[k * 2 + 2] * aspect; val by = brush[k * 2 + 3]
            val vx = bx - ax; val vy = by - ay
            val len2 = vx * vx + vy * vy
            var t = if (len2 > 0f) ((px - ax) * vx + (fy - ay) * vy) / len2 else 0f
            if (t < 0f) t = 0f else if (t > 1f) t = 1f
            val dx = px - (ax + vx * t); val dy = fy - (ay + vy * t)
            if (dx * dx + dy * dy <= r2) return true
        }
        return false
    }
}

enum class SpriteKind {
    DOT, STREAK, FILL, VIGNETTE,
    /** A hard-edged rectangle: [Sprite.size] is its width and [Sprite.length] its height (shares of the frame height). */
    BLOCK,
    /** A soft dot that adds light (it brightens what is behind it). [Sprite.size] is the width across. */
    GLOW,
    /** Shaped pictures. [Sprite.size] is the width and [Sprite.length] the height, both as a share of the frame height; [Sprite.angle] turns it. */
    CLOUD, WISP, LEAF, PETAL, BIRD,
    FLAKE, STAR6, PELLET, MAPLE, OAK, ROUND_LEAF, DRY_LEAF, FEATHER, PAPER, DROP, RING, SPARK, SEED, BUTTERFLY, BAT, BUG
}

/**
 * One little piece of an effect (a snowflake, a raindrop...). Positions are shares of the frame (0..1, from the top left).
 * [size] is a share of the frame HEIGHT, so dots stay round. [length] is only for streaks and is also a share of the height.
 */
data class Sprite(
    val kind: SpriteKind, val x: Float, val y: Float, val size: Float,
    val length: Float, val angle: Float, val alpha: Float, val color: Int
)

/** Works out where every particle is at a given moment. The video and the live preview both use this, so they match. */
object Effects {
    fun active(e: Effect, tSec: Float): Boolean = tSec >= e.startSec && (e.durSec <= 0f || tSec <= e.startSec + e.durSec)

    private fun hash(i: Int, k: Int): Float {
        val v = sin(i * 12.9898 + k * 78.233) * 43758.5453
        return (v - floor(v)).toFloat()
    }

    private fun fract(v: Float): Float = v - floor(v)

    fun sprites(e: Effect, tSec: Float): List<Sprite> {
        val raw = spritesRaw(e, tSec)
        if (e.rot == 0f && e.skx == 0f && e.sky == 0f) return raw
        return raw.map { sp ->
            if (sp.kind == SpriteKind.FILL || sp.kind == SpriteKind.VIGNETTE) sp
            else sp.copy(x = e.warpX(sp.x, sp.y), y = e.warpY(sp.x, sp.y))
        }
    }

    private fun spritesRaw(e: Effect, tSec: Float): List<Sprite> {
        if (!active(e, tSec)) return emptyList()
        val t = tSec
        val out = ArrayList<Sprite>()
        val col = e.tint
        val sp = 0.4f + e.speed * 1.6f
        val gain = e.intensity
        fun mx(u: Float) = e.x + (u - 0.5f) * e.w
        fun my(v: Float) = e.y + (v - 0.5f) * e.h
        if (EffectBank.handles(e)) { EffectBank.sprites(e, t, out); return out }
        when (e.type) {
            EffectType.SNOW -> {
                val n = (25 + 175 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.07f + 0.1f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.6f + hash(i, 3)) + i) * 0.02f)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.008f + 0.016f * hash(i, 4), 0f, 0f, 0.6f + 0.4f * hash(i, 6), col))
                }
            }
            EffectType.RAIN -> {
                val n = (30 + 270 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.9f + 0.6f * hash(i, 5)) * (0.5f + sp)
                    val y = fract(hash(i, 2) + v * t)
                    out.add(Sprite(SpriteKind.STREAK, mx(hash(i, 1)), my(y), 0.003f + 0.002f * hash(i, 3), 0.04f + 0.05f * hash(i, 4), 10f, 0.3f + 0.35f * hash(i, 6), col))
                }
            }
            EffectType.DUST -> {
                val n = (15 + 85 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.015f + 0.03f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) - v * t)
                    val x = fract(hash(i, 1) + sin(t * 0.3f + i) * 0.03f)
                    val a = 0.25f + 0.5f * (0.5f + 0.5f * sin(t * 1.5f + i * 3f))
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.004f + 0.01f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.EMBERS -> {
                val n = (10 + 60 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.1f + 0.2f * hash(i, 5)) * sp
                    val y = 1f - fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (1f + hash(i, 3)) + i) * 0.04f)
                    val a = 0.4f + 0.6f * kotlin.math.abs(sin(t * 6f + i * 2.1f))
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.004f + 0.008f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.FILM -> {
                val frame = floor(t * 18f).toInt()
                val grain = (20 + 80 * gain).toInt()
                for (i in 0 until grain) {
                    val k = i + frame * 131
                    out.add(Sprite(SpriteKind.DOT, mx(hash(k, 1)), my(hash(k, 2)), 0.003f, 0f, 0f, 0.25f, if (i % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()))
                }
                val step = floor(t * 10f).toInt()
                var scratches = 0
                if (hash(step, 7) < 0.5f) scratches++
                if (hash(step, 8) < 0.2f) scratches++
                for (j in 0 until scratches) {
                    out.add(Sprite(SpriteKind.STREAK, mx(hash(step, 9 + j)), e.y, 0.0025f, e.h, 0f, 0.5f, 0xFFFFFFFF.toInt()))
                }
                val flicker = (0.03f + 0.1f * hash(floor(t * 20f).toInt(), 11)) * gain
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, flicker, 0xFF000000.toInt()))
            }
            EffectType.VIGNETTE -> out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, 0.25f + 0.75f * gain, col))
            EffectType.FLASH -> {
                val period = 3f / (0.5f + e.speed * 2.5f)
                val phase = t % period
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, gain * exp(-9f * phase), col))
            }
            EffectType.STORM -> {
                val n = (60 + 300 * gain).toInt()
                for (i in 0 until n) {
                    val v = (1.4f + 0.8f * hash(i, 5)) * (0.5f + sp)
                    val y = fract(hash(i, 2) + v * t)
                    out.add(Sprite(SpriteKind.STREAK, mx(fract(hash(i, 1) - 0.1f * t)), my(y), 0.003f + 0.002f * hash(i, 3), 0.05f + 0.06f * hash(i, 4), 18f, 0.3f + 0.35f * hash(i, 6), col))
                }
                val period = 5f / (0.5f + e.speed * 1.5f)
                val ph = t % period
                if (ph < 0.5f) out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, gain * 0.9f * exp(-10f * ph), 0xFFFFFFFF.toInt()))
            }
            EffectType.BLIZZARD -> {
                val n = (60 + 300 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.25f + 0.3f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + 0.4f * v * t)
                    val x = fract(hash(i, 1) + v * t * 1.6f)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.006f + 0.014f * hash(i, 4), 0f, 0f, 0.5f + 0.5f * hash(i, 6), col))
                }
            }
            EffectType.FOG -> {
                // slow banks of mist drifting across, with a faint haze over everything
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.04f + 0.08f * gain, col))
                val n = 8
                for (i in 0 until n) {
                    val dir = if (i % 2 == 0) 1f else -1f
                    val x = fract(hash(i, 1) + 0.025f * sp * t * dir)
                    val w = 1.3f + 0.9f * hash(i, 3)
                    out.add(Sprite(SpriteKind.WISP, mx(x), my(0.3f + 0.6f * hash(i, 2)), w, w * 0.4f, (hash(i, 7) - 0.5f) * 14f, 0.16f + 0.3f * gain, col))
                }
            }
            EffectType.LEAVES -> {
                val n = (6 + 30 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.05f + 0.08f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.8f + hash(i, 3)) + i) * 0.07f + 0.03f * t * sp)
                    val shade = if (e.colour != 0) col else when (i % 4) { 0 -> 0xFFB5651D.toInt(); 1 -> 0xFFD9822B.toInt(); 2 -> 0xFFE0B030.toInt(); else -> 0xFF9C3D1E.toInt() }
                    val spin = (t * (40f + 90f * hash(i, 8)) * (if (i % 2 == 0) 1f else -1f)) + hash(i, 9) * 360f
                    val wobble = 0.6f + 0.4f * kotlin.math.abs(sin(t * (1.5f + hash(i, 3)) + i))
                    val sz = 0.04f + 0.04f * hash(i, 4)
                    out.add(Sprite(SpriteKind.LEAF, mx(x), my(y), sz * wobble, sz, spin, 0.95f, shade))
                }
            }
            EffectType.SPARKS -> {
                val n = (10 + 50 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.5f + 0.8f * hash(i, 5)) * sp
                    val life = fract(hash(i, 2) + v * t * 0.5f)
                    val x = hash(i, 1) + (life - 0.5f) * 0.1f * (hash(i, 3) - 0.5f) * 4f
                    out.add(Sprite(SpriteKind.STREAK, mx(x.coerceIn(0f, 1f)), my(1f - life), 0.003f, 0.02f + 0.03f * hash(i, 4), 0f, (1f - life) * 0.9f, col))
                }
            }
            EffectType.FIREFLIES -> {
                val n = (6 + 30 * gain).toInt()
                for (i in 0 until n) {
                    val x = fract(hash(i, 1) + 0.05f * sin(t * 0.4f * sp + i * 1.7f))
                    val y = fract(hash(i, 2) + 0.05f * sin(t * 0.33f * sp + i * 2.3f))
                    val a = 0.15f + 0.85f * (0.5f + 0.5f * sin(t * (1f + hash(i, 3) * 2f) + i * 3.1f))
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.012f + 0.01f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.STARS -> {
                val n = (20 + 120 * gain).toInt()
                for (i in 0 until n) {
                    val a = 0.2f + 0.8f * (0.5f + 0.5f * sin(t * (1f + 2f * e.speed) * (0.5f + hash(i, 3)) + i * 2.7f))
                    out.add(Sprite(SpriteKind.DOT, mx(hash(i, 1)), my(hash(i, 2) * 0.8f), 0.003f + 0.007f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.BUBBLES -> {
                val n = (8 + 32 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.06f + 0.1f * hash(i, 5)) * sp
                    val y = 1f - fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.7f + hash(i, 3)) + i) * 0.02f)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.02f + 0.04f * hash(i, 4), 0f, 0f, 0.35f, col))
                }
            }
            EffectType.CONFETTI -> {
                val palette = intArrayOf(0xFFFF4D6D.toInt(), 0xFFFFD23F.toInt(), 0xFF3BCEAC.toInt(), 0xFF4D9DE0.toInt(), 0xFFB85CFF.toInt(), 0xFFFFFFFF.toInt())
                val n = (20 + 100 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.12f + 0.2f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (1f + hash(i, 3) * 2f) + i) * 0.03f)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.008f + 0.012f * hash(i, 4), 0f, 0f, 0.95f, palette[i % palette.size]))
                }
            }
            EffectType.GLOW -> out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, gain * (0.12f + 0.1f * sin(t * (1f + e.speed * 2f))), col))
            EffectType.TINT -> out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.1f + 0.4f * gain, col))
            EffectType.FLICKER -> {
                val a = (0.05f + 0.35f * hash(floor(t * (6f + 14f * e.speed)).toInt(), 3)) * gain
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, a, col))
            }
            EffectType.TV_LINES -> {
                val n = (20 + 40 * gain).toInt()
                for (i in 0 until n) {
                    val y = fract(i / n.toFloat() + 0.05f * t * sp)
                    out.add(Sprite(SpriteKind.STREAK, 0.5f, my(y), 0.0025f, 2f, 90f, 0.12f + 0.15f * gain, col))
                }
            }
            EffectType.GLITCH_LINES -> {
                val step = floor(t * (6f + 14f * e.speed)).toInt()
                val n = (2 + 8 * gain).toInt()
                for (i in 0 until n) {
                    if (hash(step, 20 + i) < 0.6f) {
                        out.add(Sprite(SpriteKind.STREAK, 0.5f, my(hash(step, 40 + i)), 0.006f + 0.02f * hash(step, 60 + i), 2f, 90f, 0.3f + 0.4f * hash(step, 80 + i), col))
                    }
                }
            }
            EffectType.STROBE -> {
                val rate = 3f + 12f * e.speed
                if ((t * rate).toInt() % 2 == 0) out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, gain, col))
            }
            EffectType.PETALS -> {
                val n = (8 + 50 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.05f + 0.07f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.5f + hash(i, 3)) + i) * 0.06f + 0.03f * t * sp)
                    val spin = t * (30f + 70f * hash(i, 8)) + hash(i, 9) * 360f
                    val sz = 0.02f + 0.02f * hash(i, 4)
                    val flip = 0.5f + 0.5f * kotlin.math.abs(sin(t * (1f + hash(i, 3)) + i))
                    out.add(Sprite(SpriteKind.PETAL, mx(x), my(y), sz * flip, sz * 1.4f, spin, 0.9f, col))
                }
            }
            EffectType.GENTLE_SNOW -> {
                val n = (15 + 70 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.03f + 0.04f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * 0.4f + i) * 0.03f)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.01f + 0.02f * hash(i, 4), 0f, 0f, 0.5f + 0.4f * hash(i, 6), col))
                }
            }
            EffectType.DRIZZLE -> {
                val n = (20 + 110 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.5f + 0.3f * hash(i, 5)) * (0.5f + sp)
                    val y = fract(hash(i, 2) + v * t)
                    out.add(Sprite(SpriteKind.STREAK, mx(hash(i, 1)), my(y), 0.002f, 0.02f + 0.02f * hash(i, 4), 5f, 0.2f + 0.2f * hash(i, 6), col))
                }
            }
            EffectType.CLOUDS -> {
                val n = 5 + (6 * gain).toInt()
                for (i in 0 until n) {
                    val x = fract(hash(i, 1) + 0.018f * sp * t * (0.6f + hash(i, 3)))
                    val w = 0.55f + 0.7f * hash(i, 4)
                    out.add(Sprite(SpriteKind.CLOUD, mx(x), my(0.08f + 0.45f * hash(i, 2)), w, w * 0.5f, 0f, 0.35f + 0.5f * gain, col))
                }
            }
            EffectType.SMOKE -> {
                val n = 7 + (9 * gain).toInt()
                for (i in 0 until n) {
                    val life = fract(hash(i, 2) + 0.1f * sp * t)
                    val x = 0.15f + 0.7f * hash(i, 1) + sin(t * 0.5f + i * 1.3f) * 0.05f * (1f + life * 2f)
                    val w = 0.25f + 0.55f * life
                    val fade = kotlin.math.min(1f, life * 5f) * (1f - life)
                    out.add(Sprite(SpriteKind.WISP, mx(x), my(1.1f - 1.25f * life), w, w * 1.1f, life * 120f * (if (i % 2 == 0) 1f else -1f) + hash(i, 6) * 360f, fade * (0.2f + 0.45f * gain), col))
                }
            }
            EffectType.SHOOTING_STARS -> {
                // a bright head with a fading tail of dots, streaking across the upper sky
                val slots = 2 + (3 * gain).toInt()
                for (i in 0 until slots) {
                    val cycle = (2.6f + 2.2f * hash(i, 3)) / sp
                    val shifted = t + hash(i, 4) * cycle
                    val local = shifted % cycle
                    val dur = 0.9f / (0.6f + 0.4f * sp)
                    if (local >= dur) continue
                    val k = floor(shifted / cycle).toInt()
                    val q = local / dur
                    val dir = if (hash(i + k * 17, 5) < 0.5f) 1f else -1f
                    val x0 = (if (dir > 0f) 0.05f else 0.95f) + dir * 0.45f * hash(i + k * 17, 1)
                    val y0 = 0.05f + 0.3f * hash(i + k * 17, 2)
                    val vx = 0.5f * dir
                    val vy = 0.26f
                    val fade = kotlin.math.sin(q * 3.1416f)
                    for (j in 0 until 10) {
                        val back = j * 0.022f
                        val x = x0 + vx * (q - back)
                        val y = y0 + vy * (q - back)
                        if (q - back < 0f) continue
                        val size = (0.016f - 0.0014f * j).coerceAtLeast(0.004f)
                        out.add(Sprite(SpriteKind.DOT, mx(x), my(y), size, 0f, 0f, fade * (1f - j / 11f), col))
                    }
                }
            }
            EffectType.GOLD_DUST -> {
                val n = (30 + 120 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.02f + 0.04f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) - v * t)
                    val x = fract(hash(i, 1) + sin(t * 0.5f + i) * 0.03f)
                    val a = 0.2f + 0.8f * kotlin.math.abs(sin(t * 3f + i * 1.7f))
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.003f + 0.007f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.BOKEH -> {
                val n = 8 + (14 * gain).toInt()
                for (i in 0 until n) {
                    val x = fract(hash(i, 1) + sin(t * 0.2f * sp + i) * 0.04f)
                    val y = fract(hash(i, 2) - 0.015f * sp * t)
                    val a = (0.12f + 0.2f * (0.5f + 0.5f * sin(t * (0.5f + hash(i, 3)) + i))) * (0.5f + gain)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.04f + 0.08f * hash(i, 4), 0f, 0f, a, col))
                }
            }
            EffectType.FIREWORKS -> {
                val bursts = 2 + (3 * gain).toInt()
                for (b in 0 until bursts) {
                    val cycle = 2.4f / sp
                    val shifted = t + hash(b, 3) * cycle
                    val local = shifted % cycle
                    val k = floor(shifted / cycle).toInt()
                    val life = local / cycle
                    val cx = 0.2f + 0.6f * hash(b + k * 13, 1)
                    val cy = 0.15f + 0.4f * hash(b + k * 13, 2)
                    if (life < 0.25f) {
                        val q = life / 0.25f
                        out.add(Sprite(SpriteKind.DOT, mx(cx), my(1f - (1f - cy) * q), 0.008f, 0f, 0f, 0.9f, col))
                    } else {
                        val q = (life - 0.25f) / 0.75f
                        for (j in 0 until 24) {
                            val ang = j / 24f * 6.2832f
                            val r = 0.22f * (1f - (1f - q) * (1f - q))
                            out.add(Sprite(SpriteKind.DOT, mx(cx + cos(ang) * r * 0.6f), my(cy + sin(ang) * r + 0.1f * q * q), 0.008f, 0f, 0f, (1f - q) * 0.95f, col))
                        }
                    }
                }
            }
            EffectType.LIGHT_LEAK -> {
                val a = gain * (0.15f + 0.2f * (0.5f + 0.5f * sin(t * 0.7f * sp)))
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, a, col))
                out.add(Sprite(SpriteKind.DOT, mx(0.05f + 0.1f * sin(t * 0.5f * sp)), my(0.3f), 0.5f, 0f, 0f, gain * 0.25f, col))
            }
            EffectType.FILM_BURN -> {
                val cycle = 4f / sp
                val local = (t % cycle) / cycle
                val a = if (local < 0.3f) kotlin.math.sin(local / 0.3f * 3.1416f) else 0f
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, a * (0.3f + 0.6f * gain), col))
            }
            EffectType.ALERT -> {
                val a = gain * 0.45f * (0.5f + 0.5f * sin(t * (3f + 4f * e.speed) * 3.1416f))
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, a, col))
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, a * 1.4f, col))
            }
            EffectType.CINEMA -> {
                val h = 0.05f + 0.07f * gain
                out.add(Sprite(SpriteKind.STREAK, 0.5f, h / 2f, h, 2f, 90f, 1f, col))
                out.add(Sprite(SpriteKind.STREAK, 0.5f, 1f - h / 2f, h, 2f, 90f, 1f, col))
            }
            EffectType.BIRDS -> {
                // a flock crossing the sky, each bird flapping at its own pace
                val n = 3 + (9 * gain).toInt()
                val lead = -0.15f + 1.3f * fract(t * 0.07f * sp)
                for (i in 0 until n) {
                    val x = lead + (hash(i, 1) - 0.5f) * 0.3f - 0.05f * hash(i, 7)
                    val y = 0.28f + 0.08f * sin(t * 0.4f * sp) + (hash(i, 2) - 0.5f) * 0.16f + 0.012f * sin(t * 2.5f + i)
                    val flap = 0.3f + 0.7f * kotlin.math.abs(sin(t * (6f + 5f * hash(i, 3)) + i))
                    val sz = 0.085f + 0.05f * hash(i, 4)
                    out.add(Sprite(SpriteKind.BIRD, mx(x), my(y), sz, sz * 0.6f * flap, 0f, 0.95f, col))
                }
            }
            EffectType.ASH -> {
                val n = (15 + 90 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.025f + 0.04f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.3f + hash(i, 3)) + i) * 0.04f + 0.01f * t * sp)
                    val s = 0.008f + 0.012f * hash(i, 4)
                    val flip = 0.5f + 0.5f * kotlin.math.abs(sin(t * (0.8f + hash(i, 3)) + i))
                    out.add(Sprite(SpriteKind.PETAL, mx(x), my(y), s * flip, s * 1.2f, t * (20f + 60f * hash(i, 8)) + hash(i, 9) * 360f, 0.35f + 0.5f * hash(i, 6), col))
                }
            }
            EffectType.SUN_RAYS -> {
                val asp = 1.7778f
                val n = 4 + (6 * gain).toInt()
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.03f + 0.05f * gain, col))
                for (i in 0 until n) {
                    val phi = -8f + 62f * (i + 0.5f * hash(i, 3)) / n + 3f * sin(t * 0.3f * sp + i)
                    val rad = phi * 0.017453f
                    val len = 2.2f
                    val su = mx(0.12f) * asp
                    val sv = my(-0.08f)
                    val cu = su + sin(rad) * len / 2f
                    val cv = sv + cos(rad) * len / 2f
                    val a = (0.05f + 0.13f * gain) * (0.6f + 0.4f * sin(t * 0.8f * sp + i * 2.1f))
                    out.add(Sprite(SpriteKind.STREAK, cu / asp, cv, 0.07f + 0.12f * hash(i, 4), len, -phi, a, col))
                }
            }
            EffectType.SUN_GLARE -> {
                val pulse = 0.85f + 0.15f * sin(t * 1.3f * sp)
                val sx = mx(0.85f)
                val sy = my(0.12f)
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, (0.05f + 0.1f * gain) * pulse, col))
                out.add(Sprite(SpriteKind.DOT, sx, sy, 0.9f, 0f, 0f, (0.12f + 0.3f * gain) * pulse, col))
                out.add(Sprite(SpriteKind.DOT, sx, sy, 0.22f, 0f, 0f, 0.6f * pulse, 0xFFFFFFFF.toInt()))
                val ks = floatArrayOf(0.45f, 0.8f, 1.15f, 1.5f, 1.95f)
                val sizes = floatArrayOf(0.06f, 0.12f, 0.05f, 0.16f, 0.09f)
                for (j in ks.indices) {
                    val gx = sx + (mx(0.5f) - sx) * ks[j]
                    val gy = sy + (my(0.5f) - sy) * ks[j]
                    out.add(Sprite(SpriteKind.DOT, gx, gy, sizes[j], 0f, 0f, (0.08f + 0.18f * gain) * pulse, col))
                }
            }
            EffectType.SHAKY_EDGE -> {
                // white hand-drawn lines around the frame that wobble from one moment to the next
                val asp = 1.7778f
                val step = floor(t * (7f + 7f * e.speed)).toInt()
                val th = 0.006f + 0.012f * gain
                val l = e.x - e.w / 2f
                val r = e.x + e.w / 2f
                val tp = e.y - e.h / 2f
                val bt = e.y + e.h / 2f
                fun jit(k: Int, s: Int) = hash(step * 7 + k, s) - 0.5f
                for (k in 0 until 3) {
                    val lenV = e.h * (0.94f + 0.12f * hash(step + k, 4))
                    val lenH = e.w * asp * (0.94f + 0.12f * hash(step + k, 14))
                    val thick = th * (0.7f + 0.6f * hash(step + k, 3))
                    out.add(Sprite(SpriteKind.STREAK, l + 0.012f + jit(k, 1) * 0.02f, e.y + jit(k, 2) * 0.02f, thick, lenV, jit(k, 5) * 5f, 0.75f, col))
                    out.add(Sprite(SpriteKind.STREAK, r - 0.012f + jit(k, 6) * 0.02f, e.y + jit(k, 7) * 0.02f, thick, lenV, jit(k, 8) * 5f, 0.75f, col))
                    out.add(Sprite(SpriteKind.STREAK, e.x + jit(k, 9) * 0.02f, tp + 0.02f + jit(k, 10) * 0.03f, thick, lenH, 90f + jit(k, 11) * 3f, 0.75f, col))
                    out.add(Sprite(SpriteKind.STREAK, e.x + jit(k, 12) * 0.02f, bt - 0.02f + jit(k, 13) * 0.03f, thick, lenH, 90f + jit(k, 15) * 3f, 0.75f, col))
                }
            }
            EffectType.WHITE_EDGE -> {
                val a = (0.35f + 0.55f * gain) * (0.85f + 0.15f * sin(t * 1.5f * sp))
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, a, col))
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.04f * gain, col))
            }
            EffectType.BROKEN_SCREEN -> {
                val asp = 1.7778f
                val lt = t - e.startSec
                if (lt >= 0f) {
                    val a = 0.5f + 0.45f * gain
                    val cu = mx(0.4f) * asp
                    val cv = my(0.42f)
                    val rays = 11
                    val ringPts = Array(2) { FloatArray(rays * 2) }
                    for (i in 0 until rays) {
                        var ang = i * 6.2832f / rays + (hash(i, 1) - 0.5f) * 0.35f
                        var u = cu
                        var v = cv
                        var dist = 0f
                        for (sIdx in 0 until 4) {
                            ang += (hash(i * 5 + sIdx, 2) - 0.5f) * 0.5f
                            val len = 0.07f + 0.1f * hash(i * 5 + sIdx, 3)
                            val du = cos(ang)
                            val dv = sin(ang)
                            val th = (0.0045f - 0.0008f * sIdx)
                            out.add(Sprite(SpriteKind.STREAK, (u + du * len / 2f) / asp, v + dv * len / 2f, th, len, atan2(du, -dv) * 57.29578f, a, col))
                            u += du * len
                            v += dv * len
                            dist += len
                            if (sIdx == 0) { ringPts[0][i * 2] = u; ringPts[0][i * 2 + 1] = v }
                            if (sIdx == 2) { ringPts[1][i * 2] = u; ringPts[1][i * 2 + 1] = v }
                        }
                    }
                    for (ring in 0 until 2) {
                        for (i in 0 until rays) {
                            val j = (i + 1) % rays
                            val u0 = ringPts[ring][i * 2]
                            val v0 = ringPts[ring][i * 2 + 1]
                            val u1 = ringPts[ring][j * 2]
                            val v1 = ringPts[ring][j * 2 + 1]
                            val du = u1 - u0
                            val dv = v1 - v0
                            val len = kotlin.math.sqrt(du * du + dv * dv)
                            if (len > 0.001f) out.add(Sprite(SpriteKind.STREAK, (u0 + du / 2f) / asp, v0 + dv / 2f, 0.003f, len, atan2(du, -dv) * 57.29578f, a * 0.8f, col))
                        }
                    }
                    if (lt < 0.3f) out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.5f * exp(-12f * lt), 0xFFFFFFFF.toInt()))
                }
            }
            EffectType.REC_FRAME -> {
                val l = e.x - e.w / 2f + 0.03f
                val r = e.x + e.w / 2f - 0.03f
                val tp = e.y - e.h / 2f + 0.05f
                val bt = e.y + e.h / 2f - 0.05f
                val asp = 1.7778f
                val arm = 0.12f
                val th = 0.006f
                val a = 0.9f
                for (cx in floatArrayOf(l, r)) {
                    val dirX = if (cx == l) 1f else -1f
                    for (cy in floatArrayOf(tp, bt)) {
                        val dirY = if (cy == tp) 1f else -1f
                        out.add(Sprite(SpriteKind.STREAK, cx, cy + dirY * arm / 2f, th, arm, 0f, a, col))
                        out.add(Sprite(SpriteKind.STREAK, cx + dirX * arm / 2f / asp, cy, th, arm, 90f, a, col))
                    }
                }
                val on = ((t * 1.2f).toInt() % 2 == 0)
                out.add(Sprite(SpriteKind.DOT, l + 0.05f, tp + 0.07f, 0.035f, 0f, 0f, if (on) 1f else 0.1f, 0xFFE02020.toInt()))
                out.add(Sprite(SpriteKind.STREAK, e.x, e.y, th * 0.7f, 0.05f, 0f, 0.7f, col))
                out.add(Sprite(SpriteKind.STREAK, e.x, e.y, th * 0.7f, 0.05f, 90f, 0.7f, col))
            }
            EffectType.NIGHT_TINT -> {
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.15f + 0.4f * gain, col))
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, 0.3f * gain, 0xFF000010.toInt()))
            }
            EffectType.SEPIA -> {
                out.add(Sprite(SpriteKind.FILL, 0.5f, 0.5f, 0f, 0f, 0f, 0.25f + 0.4f * gain, col))
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, 0.35f + 0.4f * gain, 0xFF2B1A0A.toInt()))
                val frame = floor(t * 12f).toInt()
                for (i in 0 until 12) {
                    val k = i + frame * 91
                    out.add(Sprite(SpriteKind.DOT, mx(hash(k, 1)), my(hash(k, 2)), 0.003f, 0f, 0f, 0.3f, 0xFF1A1006.toInt()))
                }
            }
            EffectType.SHAKE, EffectType.QUAKE, EffectType.PULSE, EffectType.SWAY, EffectType.WOBBLE,
            EffectType.BOUNCE, EffectType.FLOAT, EffectType.JOLT, EffectType.PUNCH -> Unit
            EffectType.AUDIO_WAVE -> {
                // bars that jump like a live sound recording: tallest in the middle, a few red spikes
                val asp = 1.7778f
                val n = 34 + (40 * gain).toInt()
                val step = floor(t * (8f + 10f * e.speed)).toInt()
                val own = e.colour != 0
                for (i in 0 until n) {
                    val u = (i + 0.5f) / n
                    val d = (u - 0.5f) / 0.3f
                    val env = exp(-d * d)
                    val nz = 0.25f + 0.75f * hash(step * 3 + i, 7)
                    val spike = !own && hash(step + i * 5, 9) > 0.88f
                    val hgt = (env * nz * (0.14f + 0.4f * gain) * (if (spike) 1.45f else 1f)).coerceAtLeast(0.012f) * e.h
                    val c = if (own) col else if (spike) 0xFFE5314B.toInt()
                        else if (u < 0.45f) mix(0xFFFF9A1F.toInt(), 0xFFFFD233.toInt(), u / 0.45f)
                        else mix(0xFFFFD233.toInt(), 0xFF35D6E0.toInt(), ((u - 0.45f) / 0.55f).coerceIn(0f, 1f))
                    out.add(Sprite(SpriteKind.STREAK, mx(u), e.y, (e.w / n) * asp * 0.55f, hgt, 0f, 0.95f, c))
                }
            }
            EffectType.RUSH_EDGES -> {
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, 0.3f + 0.45f * gain, col))
                edgeStreaks(out, e, t, 26 + (40 * gain).toInt(), 0.12f, 0.34f, 12f + 10f * e.speed, 0.9f)
            }
            EffectType.FEAR_EDGES -> {
                val breathe = 0.8f + 0.2f * sin(t * 2f * sp)
                out.add(Sprite(SpriteKind.VIGNETTE, 0.5f, 0.5f, 0f, 0f, 0f, (0.15f + 0.3f * gain) * breathe, col))
                edgeStreaks(out, e, t, 10 + (16 * gain).toInt(), 0.05f, 0.15f, 7f + 6f * e.speed, 0.7f)
            }
            EffectType.SNOW_BREEZE -> {
                // snow carried sideways by gusts of wind
                val n = (40 + 170 * gain).toInt()
                val gust = t + 0.5f * sin(t * 0.8f)
                for (i in 0 until n) {
                    val v = (0.1f + 0.2f * hash(i, 5)) * sp
                    val x = fract(hash(i, 1) + v * gust)
                    val y = fract(hash(i, 2) + (0.03f + 0.05f * hash(i, 3)) * sp * t) + 0.02f * sin(t * 1.7f + i)
                    val a = 0.55f + 0.45f * hash(i, 6)
                    val sz = 0.006f + 0.015f * hash(i, 4)
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y.coerceIn(0f, 1f)), sz, 0f, 0f, a, col))
                    if (i % 5 == 0) out.add(Sprite(SpriteKind.STREAK, mx(x), my(y.coerceIn(0f, 1f)), sz * 0.6f, 0.03f + 0.05f * hash(i, 8), 90f, a * 0.4f, col))
                }
            }
            EffectType.SMOKE_DRIFT -> {
                val n = 6 + (8 * gain).toInt()
                for (i in 0 until n) {
                    val life = fract(hash(i, 2) + 0.07f * sp * t)
                    val x = -0.2f + 1.4f * life
                    val y = 0.2f + 0.6f * hash(i, 1) + sin(t * 0.6f + i) * 0.04f
                    val w = 0.3f + 0.35f * hash(i, 4)
                    val a = sin(life * 3.1416f) * (0.15f + 0.4f * gain)
                    out.add(Sprite(SpriteKind.WISP, mx(x), my(y), w, w * 0.9f, hash(i, 6) * 360f + life * 80f, a, col))
                }
            }
            else -> Unit
        }
        return out
    }

    private fun mix(a: Int, b: Int, f: Float): Int {
        fun ch(shift: Int) = (((a shr shift) and 0xFF) + ((((b shr shift) and 0xFF) - ((a shr shift) and 0xFF)) * f)).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** White streaks that start at the edges of the frame and rush toward the middle. They jump to new places a few times a second. */
    private fun edgeStreaks(out: MutableList<Sprite>, e: Effect, t: Float, count: Int, minLen: Float, maxLen: Float, rate: Float, alphaScale: Float) {
        val asp = 1.7778f
        val step = floor(t * rate).toInt()
        for (i in 0 until count) {
            val p = hash(step * 13 + i, 1)
            val side = (p * 4f).toInt().coerceIn(0, 3)
            val along = fract(p * 4f)
            val sx0: Float; val sy0: Float
            when (side) { 0 -> { sx0 = 0f; sy0 = along }; 1 -> { sx0 = 1f; sy0 = along }; 2 -> { sx0 = along; sy0 = 0f }; else -> { sx0 = along; sy0 = 1f } }
            var ux = (0.5f - sx0) * asp
            var uy = 0.5f - sy0
            val l = kotlin.math.sqrt(ux * ux + uy * uy)
            ux /= l; uy /= l
            val len = minLen + (maxLen - minLen) * hash(step * 13 + i, 2)
            val cx = sx0 + ux * len / 2f / asp
            val cy = sy0 + uy * len / 2f
            val ang = atan2(-ux, uy) * 57.29578f
            out.add(Sprite(SpriteKind.STREAK, e.x + (cx - 0.5f) * e.w, e.y + (cy - 0.5f) * e.h, 0.003f + 0.006f * hash(step * 13 + i, 3), len, ang, alphaScale * (0.35f + 0.5f * hash(step * 13 + i, 4)), e.tint))
        }
    }

    /** The whole picture trembles: (move sideways, move up/down, extra zoom), as shares of the frame. */
    fun shake(e: Effect, tSec: Float): Triple<Float, Float, Float> {
        if (!active(e, tSec)) return Triple(0f, 0f, 1f)
        if (e.type == EffectType.PULSE) {
            val period = 1.2f / (0.5f + e.speed * 1.5f)
            val ph = (tSec % period) / period
            return Triple(0f, 0f, 1f + 0.12f * e.intensity * (exp(-ph * 8f) * sin(ph * 3.1416f * 2f).coerceAtLeast(0f) + exp(-ph * 6f) * 0.5f))
        }
        if (e.type == EffectType.SWAY) {
            val a = 0.01f + 0.05f * e.intensity
            return Triple(a * sin(tSec * (0.6f + 2f * e.speed)), 0f, 1f + a * 1.5f)
        }
        when (e.type) {
            EffectType.BOUNCE -> {
                val a = 0.01f + 0.05f * e.intensity
                return Triple(0f, -a * kotlin.math.abs(sin(tSec * (2f + 5f * e.speed))), 1f + a * 2f)
            }
            EffectType.FLOAT -> {
                val a = 0.01f + 0.03f * e.intensity
                val k = 0.5f + 1.5f * e.speed
                return Triple(a * sin(tSec * 0.9f * k), a * cos(tSec * 0.65f * k), 1f + a * 2.5f)
            }
            EffectType.JOLT -> {
                val period = 1.6f / (0.5f + e.speed * 1.5f)
                val ph = tSec % period
                val amp = 0.01f + 0.05f * e.intensity
                val decay = exp(-ph * 9f)
                return Triple(amp * decay * sin(ph * 60f), amp * decay * cos(ph * 53f), 1f + amp * 2.5f)
            }
            EffectType.PUNCH -> {
                val period = 1.6f / (0.5f + e.speed * 1.5f)
                val ph = (tSec % period) / period
                return Triple(0f, 0f, 1f + 0.2f * e.intensity * exp(-ph * 6f))
            }
            EffectType.CAMERA -> return EffectBank.camera(e, tSec)
            EffectType.BEAT -> return EffectBank.beatCamera(e, tSec)
            else -> Unit
        }
        if (e.type != EffectType.SHAKE && e.type != EffectType.QUAKE) return Triple(0f, 0f, 1f)
        val amp = (if (e.type == EffectType.QUAKE) 0.012f else 0.003f) + 0.02f * e.intensity
        val k = 6f + 30f * e.speed
        val dx = amp * (sin(tSec * k) + 0.5f * sin(tSec * k * 2.3f + 1.7f))
        val dy = amp * (sin(tSec * k * 1.3f + 0.4f) + 0.5f * sin(tSec * k * 2.9f))
        return Triple(dx, dy, 1f + amp * 2.5f)
    }
}
