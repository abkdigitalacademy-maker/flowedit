package com.loloapps.flowedit.render

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/** Makes the built-in sound effects out of maths. Each is 44100 Hz stereo, 16 bit (left, right, left, right ...). */
object BuiltinSounds {
    const val RATE = 44100

    fun make(id: String): ShortArray = when (id) {
        "whoosh" -> whoosh()
        "pop" -> pop()
        "ding" -> ding()
        "thud" -> thud()
        else -> click()
    }

    private fun stereo(mono: FloatArray): ShortArray {
        val out = ShortArray(mono.size * 2)
        for (i in mono.indices) {
            val v = (tanh(mono[i].toDouble()) * 32000).toInt().coerceIn(-32768, 32767).toShort()
            out[i * 2] = v
            out[i * 2 + 1] = v
        }
        return out
    }

    private fun whoosh(): ShortArray {
        val n = (RATE * 0.8).toInt()
        val m = FloatArray(n)
        val rnd = java.util.Random(7)
        var low = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val env = (sin(PI * t).toFloat()).let { it * it }
            // The filter opens and closes, which gives the "swoosh".
            val k = (0.02f + 0.35f * sin(PI * t).toFloat())
            low += k * ((rnd.nextFloat() * 2f - 1f) - low)
            m[i] = low * env * 3.2f
        }
        return stereo(m)
    }

    private fun pop(): ShortArray {
        val n = (RATE * 0.18).toInt()
        val m = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val freq = 180.0 + 700.0 * exp(-t * 40.0)
            phase += 2 * PI * freq / RATE
            m[i] = (sin(phase) * exp(-t * 22.0) * 1.6).toFloat()
        }
        return stereo(m)
    }

    private fun ding(): ShortArray {
        val n = (RATE * 1.1).toInt()
        val m = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val v = sin(2 * PI * 1318.5 * t) + 0.4 * sin(2 * PI * 2637.0 * t) + 0.15 * sin(2 * PI * 3951.0 * t)
            m[i] = (v * exp(-t * 4.5) * 0.9).toFloat()
        }
        return stereo(m)
    }

    private fun thud(): ShortArray {
        val n = (RATE * 0.5).toInt()
        val m = FloatArray(n)
        val rnd = java.util.Random(3)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val freq = 45.0 + 70.0 * exp(-t * 18.0)
            phase += 2 * PI * freq / RATE
            val click = (rnd.nextFloat() * 2f - 1f) * exp(-t * 120.0).toFloat() * 0.5f
            m[i] = (sin(phase) * exp(-t * 9.0) * 2.0).toFloat() + click
        }
        return stereo(m)
    }

    private fun click(): ShortArray {
        val n = (RATE * 0.06).toInt()
        val m = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            m[i] = (sin(2 * PI * 2200.0 * t) * exp(-t * 90.0) * 1.2).toFloat()
        }
        return stereo(m)
    }
}
