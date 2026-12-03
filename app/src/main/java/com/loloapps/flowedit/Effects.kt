package com.loloapps.flowedit

import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

enum class EffectType(val label: String, val defaultColor: Int) {
    SNOW("Snow", 0xFFFFFFFF.toInt()),
    RAIN("Rain", 0xFFCFE3FF.toInt()),
    DUST("Dust", 0xFFFFE6B0.toInt()),
    EMBERS("Embers", 0xFFFF8A1E.toInt()),
    FILM("Old film", 0xFFFFFFFF.toInt()),
    VIGNETTE("Vignette", 0xFF000000.toInt()),
    SHAKE("Shake", 0xFFFFFFFF.toInt()),
    FLASH("Flash", 0xFFFFFFFF.toInt())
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
            EffectType.SHAKE -> Unit
        }
        return out
    }

    /** The whole picture trembles: (move sideways, move up/down, extra zoom), as shares of the frame. */
    fun shake(e: Effect, tSec: Float): Triple<Float, Float, Float> {
        if (e.type != EffectType.SHAKE || !active(e, tSec)) return Triple(0f, 0f, 1f)
        val amp = 0.003f + 0.02f * e.intensity
        val k = 6f + 30f * e.speed
        val dx = amp * (sin(tSec * k) + 0.5f * sin(tSec * k * 2.3f + 1.7f))
        val dy = amp * (sin(tSec * k * 1.3f + 0.4f) + 0.5f * sin(tSec * k * 2.9f))
        return Triple(dx, dy, 1f + amp * 2.5f)
    }
}
