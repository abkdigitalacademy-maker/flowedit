package com.loloapps.flowedit

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

enum class EffectType(val label: String, val defaultColor: Int, val group: String) {
    SNOW("Snow", 0xFFFFFFFF.toInt(), "Weather"),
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
    VIGNETTE("Vignette", 0xFF000000.toInt(), "Looks"),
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
    STROBE("Strobe", 0xFFFFFFFF.toInt(), "Movement")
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
    val durSec: Float = 0f
) {
    val tint: Int get() = if (colour == 0) type.defaultColor else colour
}

enum class SpriteKind { DOT, STREAK, FILL, VIGNETTE }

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
        if (!active(e, tSec)) return emptyList()
        val t = tSec
        val out = ArrayList<Sprite>()
        val col = e.tint
        val sp = 0.4f + e.speed * 1.6f
        val gain = e.intensity
        fun mx(u: Float) = e.x + (u - 0.5f) * e.w
        fun my(v: Float) = e.y + (v - 0.5f) * e.h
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
                val n = 7
                for (i in 0 until n) {
                    val x = fract(hash(i, 1) + 0.02f * sp * t * (if (i % 2 == 0) 1f else -1f))
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(0.35f + 0.55f * hash(i, 2)), 0.5f + 0.4f * hash(i, 3), 0f, 0f, 0.1f + 0.22f * gain, col))
                }
            }
            EffectType.LEAVES -> {
                val n = (6 + 34 * gain).toInt()
                for (i in 0 until n) {
                    val v = (0.05f + 0.08f * hash(i, 5)) * sp
                    val y = fract(hash(i, 2) + v * t)
                    val x = fract(hash(i, 1) + sin(t * (0.8f + hash(i, 3)) + i) * 0.06f + 0.03f * t * sp)
                    val shade = if (i % 3 == 0) 0xFFB5651D.toInt() else if (i % 3 == 1) col else 0xFFE0A030.toInt()
                    out.add(Sprite(SpriteKind.DOT, mx(x), my(y), 0.014f + 0.018f * hash(i, 4), 0f, 0f, 0.9f, shade))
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
            EffectType.SHAKE, EffectType.QUAKE, EffectType.PULSE, EffectType.SWAY -> Unit
        }
        return out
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
        if (e.type != EffectType.SHAKE && e.type != EffectType.QUAKE) return Triple(0f, 0f, 1f)
        val amp = (if (e.type == EffectType.QUAKE) 0.012f else 0.003f) + 0.02f * e.intensity
        val k = 6f + 30f * e.speed
        val dx = amp * (sin(tSec * k) + 0.5f * sin(tSec * k * 2.3f + 1.7f))
        val dy = amp * (sin(tSec * k * 1.3f + 0.4f) + 0.5f * sin(tSec * k * 2.9f))
        return Triple(dx, dy, 1f + amp * 2.5f)
    }
}
