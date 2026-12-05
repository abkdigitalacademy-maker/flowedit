package com.loloapps.flowedit.render

import com.loloapps.flowedit.BuiltinSound
import com.loloapps.flowedit.SoundKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/** Makes the built-in sound effects out of maths. Each is 44100 Hz stereo, 16 bit (left, right, left, right ...). */
object BuiltinSounds {
    const val RATE = 44100

    private class Def(val info: BuiltinSound, val make: () -> ShortArray)

    private val defs = ArrayList<Def>()
    private val cache = HashMap<String, ShortArray>()

    private fun add(id: String, label: String, kind: SoundKind, group: String, make: () -> FloatArray) {
        defs.add(Def(BuiltinSound(id, label, kind, group)) { finish(if (kind == SoundKind.TRANSITION) soften(make()) else make()) })
    }

    /** Takes the harsh edge off a transition sound: gentle top cut, slow start, soft ending. */
    private fun soften(m: FloatArray): FloatArray {
        val out = FloatArray(m.size)
        var y = 0f
        val fadeIn = (RATE * 0.02).toInt().coerceAtMost(m.size / 3).coerceAtLeast(1)
        val fadeOut = (RATE * 0.07).toInt().coerceAtMost(m.size / 2).coerceAtLeast(1)
        for (i in m.indices) {
            y += 0.55f * (m[i] - y)
            var v = y
            if (i < fadeIn) v *= i.toFloat() / fadeIn
            if (i > m.size - fadeOut) v *= (m.size - i).toFloat() / fadeOut
            out[i] = v
        }
        return out
    }

    /** Noise squeezed into a band whose centre slides from [f0] to [f1] Hz: the body of a smooth whoosh. */
    private fun sweepNoise(sec: Double, seed: Long, f0: Double, f1: Double, q: Double, a: (Double) -> Double): FloatArray {
        val len = n(sec)
        val m = FloatArray(len)
        val r = java.util.Random(seed)
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        for (i in 0 until len) {
            val u = i.toDouble() / len
            val f = f0 * (f1 / f0).pow(u)
            val w0 = 2 * PI * f.coerceIn(60.0, 9000.0) / RATE
            val alpha = sin(w0) / (2 * q)
            val b0 = alpha / (1 + alpha)
            val a1 = -2 * kotlin.math.cos(w0) / (1 + alpha)
            val a2 = (1 - alpha) / (1 + alpha)
            val x = r.nextDouble() * 2 - 1
            val y = b0 * x - b0 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            m[i] = (y * a(i.toDouble() / RATE) * 7.0).toFloat()
        }
        return m
    }

    private fun addLegacy(id: String, label: String, kind: SoundKind, group: String, make: () -> ShortArray) {
        defs.add(Def(BuiltinSound(id, label, kind, group), make))
    }

    /** Every built-in sound, in the order they are shown. */
    val list: List<BuiltinSound> by lazy { defs.map { it.info } }

    /** The sound if it has already been made, otherwise null (nothing is made). */
    @Synchronized
    fun peek(id: String): ShortArray? = cache[id]

    @Synchronized
    fun make(id: String): ShortArray {
        cache[id]?.let { return it }
        val d = defs.firstOrNull { it.info.id == id } ?: defs.first { it.info.id == "click" }
        val data = d.make()
        cache[id] = data
        return data
    }

    // ------------------------------------------------------------------ small tools

    private fun n(sec: Double) = (RATE * sec).toInt().coerceAtLeast(1)

    /** Low-passed noise. [k] (0..1) is how open the filter is, [a] the loudness; both take the time in seconds. */
    private fun noise(sec: Double, seed: Long, k: (Double) -> Double, a: (Double) -> Double, high: Boolean = false): FloatArray {
        val len = n(sec)
        val m = FloatArray(len)
        val r = java.util.Random(seed)
        var low = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val x = r.nextDouble() * 2 - 1
            low += k(t).coerceIn(0.001, 1.0) * (x - low)
            m[i] = ((if (high) x - low else low) * a(t)).toFloat()
        }
        return m
    }

    /** A tone whose pitch [f] and loudness [a] change with time (seconds). [h2], [h3] add the 2nd and 3rd harmonics. */
    private fun tone(sec: Double, f: (Double) -> Double, a: (Double) -> Double, h2: Double = 0.0, h3: Double = 0.0): FloatArray {
        val len = n(sec)
        val m = FloatArray(len)
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            ph += 2 * PI * f(t) / RATE
            m[i] = ((sin(ph) + h2 * sin(2 * ph) + h3 * sin(3 * ph)) * a(t)).toFloat()
        }
        return m
    }

    /** A struck bell or gong: several partials that fade away. */
    private fun bellTone(base: Double, sec: Double, decay: Double, ratios: DoubleArray = doubleArrayOf(1.0, 2.0, 2.76, 5.4)): FloatArray {
        val len = n(sec)
        val m = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            var v = 0.0
            for ((k, r) in ratios.withIndex()) v += sin(2 * PI * base * r * t) * exp(-t * decay * (1 + k * 0.7)) / (1 + k * 0.6)
            m[i] = (v * (1 - exp(-t * 800))).toFloat()
        }
        return m
    }

    private fun pluck(freq: Double, sec: Double, decay: Double) =
        tone(sec, { freq }, { exp(-it * decay) * (1 - exp(-it * 1000)) }, 0.35, 0.12)

    private fun layer(sec: Double, vararg parts: Pair<Double, FloatArray>): FloatArray {
        val out = FloatArray(n(sec))
        for ((at, p) in parts) {
            val o = n(at) - 1
            for (i in p.indices) {
                val j = o + i
                if (j >= 0 && j < out.size) out[j] += p[i]
            }
        }
        return out
    }

    private fun FloatArray.g(x: Double): FloatArray {
        val o = FloatArray(size)
        for (i in indices) o[i] = (this[i] * x).toFloat()
        return o
    }

    private fun bell(x: Double): Double { val s = sin(PI * x.coerceIn(0.0, 1.0)); return s * s }
    private fun hit(t: Double, d: Double) = (1 - exp(-t * 1500)) * exp(-t * d)

    /** Short noise bursts at random moments (clicks, crackles, claps). */
    private fun crackles(sec: Double, seed: Long, perSecond: Double, k: Double, decay: Double, level: Double): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        val count = (sec * perSecond).toInt()
        for (c in 0 until count) {
            val at = r.nextDouble() * (sec - 0.05)
            val burst = noise(0.05, seed + c, { k * (0.5 + r.nextDouble()) }, { hit(it, decay) * level * (0.3 + r.nextDouble() * 0.7) }, true)
            parts.add(Pair(at, burst))
        }
        return layer(sec, *parts.toTypedArray())
    }


    // ------------------------------------------------------------------ more lifelike building blocks

    /** Noise squeezed into a narrow band around [f] Hz ([q] bigger = narrower, more ringing). */
    private fun resNoise(sec: Double, seed: Long, f: Double, q: Double, a: (Double) -> Double): FloatArray {
        val len = n(sec)
        val m = FloatArray(len)
        val r = java.util.Random(seed)
        val w0 = 2 * PI * f.coerceIn(30.0, 9000.0) / RATE
        val alpha = sin(w0) / (2 * q)
        val b0 = alpha / (1 + alpha)
        val a1 = -2 * kotlin.math.cos(w0) / (1 + alpha)
        val a2 = (1 - alpha) / (1 + alpha)
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in 0 until len) {
            val x = r.nextDouble() * 2 - 1
            val y = b0 * x - b0 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            m[i] = (y * a(i.toDouble() / RATE) * 6.0).toFloat()
        }
        return m
    }

    /** Copies of a sound that come back quieter and later, like a room or a cave. */
    private fun echoes(m: FloatArray, tail: Double, vararg taps: Pair<Double, Double>): FloatArray {
        val sec = m.size.toDouble() / RATE + tail
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, m))
        for ((d, g) in taps) parts.add(Pair(d, m.g(g)))
        return layer(sec, *parts.toTypedArray())
    }

    /** One footstep. [surface]: 0 hard floor, 1 gravel, 2 wood, 3 grass or soft ground. */
    private fun footstep(seed: Long, surface: Int, pitch: Double): FloatArray {
        val r = java.util.Random(seed)
        val heelF = 90.0 * pitch
        val parts = ArrayList<Pair<Double, FloatArray>>()
        // the heel lands: a low thump and a dull slap
        parts.add(Pair(0.0, tone(0.14, { heelF * (1.0 - 0.45 * it / 0.14) }, { hit(it, if (surface == 3) 55.0 else 38.0) * 1.3 })))
        parts.add(Pair(0.0, resNoise(0.12, seed + 1, 220.0 * pitch, 1.4) { hit(it, if (surface == 3) 45.0 else 30.0) * (if (surface == 3) 1.5 else 2.6) }))
        // then the sole comes down
        val toeAt = 0.075 + r.nextDouble() * 0.02
        when (surface) {
            0 -> {
                parts.add(Pair(0.0, resNoise(0.06, seed + 2, 2600.0, 2.0) { hit(it, 90.0) * 2.0 }))
                parts.add(Pair(toeAt, resNoise(0.08, seed + 3, 1300.0 * pitch, 1.6) { hit(it, 55.0) * 1.8 }))
            }
            1 -> {
                parts.add(Pair(toeAt, resNoise(0.1, seed + 3, 900.0, 1.2) { hit(it, 40.0) * 1.2 }))
                for (c in 0 until 16) {
                    val at = r.nextDouble() * 0.16
                    parts.add(Pair(at, resNoise(0.02, seed + 10 + c, 2500.0 + r.nextDouble() * 3500.0, 1.0) { hit(it, 220.0) * (0.5 + r.nextDouble()) * 1.6 }))
                }
            }
            2 -> {
                parts.add(Pair(0.0, resNoise(0.25, seed + 2, 380.0 * pitch, 9.0) { hit(it, 14.0) * 3.0 }))
                parts.add(Pair(toeAt, resNoise(0.15, seed + 3, 520.0 * pitch, 7.0) { hit(it, 20.0) * 2.0 }))
            }
            else -> {
                parts.add(Pair(0.02, noise(0.25, seed + 3, { 0.1 }, { bell(it / 0.25) * 0.5 })))
                parts.add(Pair(toeAt, resNoise(0.1, seed + 4, 700.0, 0.9) { hit(it, 30.0) * 0.8 }))
            }
        }
        return layer(0.34, *parts.toTypedArray())
    }

    /** A person walking: [steps] footsteps, [pace] seconds apart, a little uneven like real life. */
    private fun walk(steps: Int, pace: Double, surface: Int, seed: Long): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until steps) {
            val at = c * pace + (r.nextDouble() - 0.5) * pace * 0.12
            val pitch = (if (c % 2 == 0) 1.0 else 1.12) * (0.94 + r.nextDouble() * 0.12)
            parts.add(Pair(maxOf(0.0, at), footstep(seed + c * 31L, surface, pitch).g(0.82 + r.nextDouble() * 0.18)))
        }
        return layer(steps * pace + 0.4, *parts.toTypedArray())
    }

    /** Rolling thunder: slow deep rumbles that crash, roll on and fade. [crack] adds the sharp first bang. */
    private fun thunder(seed: Long, sec: Double, deep: Double, rolls: Int, decay: Double, crack: Boolean, attack: Double): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        if (crack) {
            parts.add(Pair(0.0, noise(0.35, seed + 1, { 0.5 }, { hit(it, 14.0) * 2.0 }, true)))
            parts.add(Pair(0.0, resNoise(0.4, seed + 2, 700.0, 0.6) { hit(it, 9.0) * 3.0 }))
        }
        for (i in 0 until rolls) {
            val at = attack + (if (i == 0) 0.0 else r.nextDouble() * (sec * 0.6))
            val dur = (sec - at).coerceAtLeast(0.6)
            val d = decay * (0.7 + r.nextDouble() * 0.9)
            val amp = (1.0 - i.toDouble() / (rolls + 1)) * (0.6 + r.nextDouble() * 0.6)
            val kk = deep * (0.7 + r.nextDouble() * 0.7)
            parts.add(Pair(at, noise(dur, seed + 10 + i, { kk }, { (1 - exp(-it * 7.0)) * exp(-it * d) * amp * 9.0 })))
        }
        parts.add(Pair(attack, tone(sec, { 48.0 - 10.0 * it / sec }, { (1 - exp(-it * 5.0)) * exp(-it * decay * 0.9) * 0.9 })))
        return layer(sec, *parts.toTypedArray())
    }

    /** A water drop: a quick rising "bloop", a tiny click and the echo of a damp room. */
    private fun droplet(f0: Double): FloatArray {
        val plop = tone(0.2, { f0 * (1.0 + 5.0 * (1 - exp(-it * 45.0))) }, { hit(it, 38.0) * 0.9 })
        val tick = noise(0.01, 5, { 0.6 }, { hit(it, 600.0) * 0.6 }, true)
        return layer(0.25, Pair(0.0, plop), Pair(0.0, tick))
    }

    private fun dripping(seed: Long, sec: Double, gap: Double, lowF: Double, highF: Double, echo: Boolean): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        var at = 0.1 + r.nextDouble() * 0.3
        while (at < sec - 0.3) {
            var d = droplet(lowF + r.nextDouble() * (highF - lowF)).g(0.6 + r.nextDouble() * 0.4)
            if (echo) d = echoes(d, 0.0, Pair(0.11, 0.4), Pair(0.22, 0.22), Pair(0.34, 0.12))
            parts.add(Pair(at, d))
            at += gap * (0.6 + r.nextDouble() * 0.9)
        }
        return layer(sec, *parts.toTypedArray())
    }

    /** One drum hit: a deep pitch-dropping boom, the slap of the skin and a little room. */
    private fun drumHit(f: Double, ring: Double, slap: Double): FloatArray {
        val body = layer(
            0.9,
            Pair(0.0, tone(0.9, { f * (1.0 + 0.9 * exp(-it * 28.0)) }, { hit(it, ring) * 1.6 }, 0.2)),
            Pair(0.0, tone(0.5, { f * 1.65 * (1.0 + 0.5 * exp(-it * 25.0)) }, { hit(it, ring * 1.7) * 0.6 })),
            Pair(0.0, resNoise(0.08, 77, 1000.0, 1.8) { hit(it, 70.0) * slap }),
            Pair(0.0, noise(0.5, 78, { 0.05 }, { hit(it, 7.0) * 0.5 }))
        )
        return echoes(body, 0.4, Pair(0.09, 0.22), Pair(0.19, 0.12))
    }

    /** A crowd talking. Lots of voices, each saying short "syllables" with a mouth-shaped sound. */
    private fun babble(seed: Long, sec: Double, voices: Int, f0Low: Double, f0High: Double, sylSec: Double, bright: Double, swell: Boolean, shout: Boolean): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (v in 0 until voices) {
            val f0 = f0Low + r.nextDouble() * (f0High - f0Low)
            var at = r.nextDouble() * sylSec
            while (at < sec - sylSec) {
                val dur = sylSec * (0.6 + r.nextDouble() * 0.8)
                val f1 = (450.0 + r.nextDouble() * 450.0) * bright
                val f2 = (1000.0 + r.nextDouble() * 1300.0) * bright
                val level = (if (swell) bell(at / sec).pow(0.6) else 1.0) * (0.5 + r.nextDouble() * 0.6) * (if (shout) 1.6 else 1.0)
                val s = layer(
                    dur,
                    Pair(0.0, resNoise(dur, seed + v * 1000L + at.toLong(), f1, 3.5) { bell(it / dur) * 0.9 }),
                    Pair(0.0, resNoise(dur, seed + v * 1000L + 7, f2, 4.5) { bell(it / dur) * 0.5 }),
                    Pair(0.0, tone(dur, { f0 * (1.0 + 0.08 * sin(it * 9.0 + v)) }, { bell(it / dur) * 0.28 }, 0.8, 0.5))
                )
                parts.add(Pair(at, s.g(level)))
                at += dur + r.nextDouble() * sylSec * (if (shout) 0.5 else 1.6)
            }
        }
        parts.add(Pair(0.0, noise(sec, seed + 5, { 0.03 }, { 0.5 })))
        return layer(sec, *parts.toTypedArray())
    }

    /** One metal link clinking: a few high, ringing, not-quite-musical tones. */
    private fun clink(scale: Double, seed: Long): FloatArray {
        val r = java.util.Random(seed)
        val freqs = doubleArrayOf(2150.0, 3340.0, 4920.0, 6730.0)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for ((i, f) in freqs.withIndex()) {
            val ff = f * scale * (0.97 + r.nextDouble() * 0.06)
            val dec = 22.0 + 14.0 * i + r.nextDouble() * 10.0
            parts.add(Pair(0.0, tone(0.3, { ff }, { hit(it, dec) * (0.9 - 0.18 * i) })))
        }
        parts.add(Pair(0.0, noise(0.02, seed + 1, { 0.7 }, { hit(it, 300.0) * 0.8 }, true)))
        return layer(0.3, *parts.toTypedArray())
    }

    /** Chains: bursts of clinks, a dull drag between them. */
    private fun chainsSound(seed: Long, sec: Double, burst: Int, scale: Double, drag: Boolean): FloatArray {
        val r = java.util.Random(seed)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        var at = 0.05
        var c = 0
        while (at < sec - 0.35) {
            val count = burst / 2 + r.nextInt(burst / 2 + 1)
            for (k in 0 until count) {
                val a = at + k * (0.025 + r.nextDouble() * 0.05)
                if (a < sec - 0.3) parts.add(Pair(a, clink(scale * (0.8 + r.nextDouble() * 0.5), seed + c * 17L).g(0.4 + r.nextDouble() * 0.6)))
                c++
            }
            val len = count * 0.06
            if (drag) parts.add(Pair(at, resNoise(len + 0.1, seed + 900 + c, 1700.0, 1.1) { bell(it / (len + 0.1)) * 0.5 }))
            at += len + 0.2 + r.nextDouble() * 0.5
        }
        return layer(sec, *parts.toTypedArray())
    }

    private fun finish(m: FloatArray): ShortArray {
        var peak = 0f
        for (v in m) if (abs(v) > peak) peak = abs(v)
        val gain = if (peak > 0f) 0.85f / peak else 1f
        val fade = (RATE * 0.01).toInt().coerceAtMost(m.size / 2).coerceAtLeast(1)
        val out = ShortArray(m.size * 2)
        for (i in m.indices) {
            var v = m[i] * gain
            if (i > m.size - fade) v *= (m.size - i).toFloat() / fade
            val s = (v * 32000).toInt().coerceIn(-32768, 32767).toShort()
            out[i * 2] = s
            out[i * 2 + 1] = s
        }
        return out
    }

    // ------------------------------------------------------------------ the list

    init {
        val T = SoundKind.TRANSITION
        val S = SoundKind.SCENE
        val P = SoundKind.POP

        // ---- transition sounds
        add("sm_whoosh", "Smooth whoosh", T, "Smooth") { sweepNoise(0.75, 61, 300.0, 2400.0, 1.2) { bell(it / 0.75) } }
        add("sm_swell", "Soft swell", T, "Smooth") { sweepNoise(1.1, 62, 200.0, 1600.0, 1.0) { (it / 1.1).pow(2.0) * exp(-(it / 1.1).pow(6.0) * 2.0) } }
        add("sm_swipe", "Soft swipe down", T, "Smooth") { sweepNoise(0.55, 63, 2000.0, 500.0, 1.1) { bell(it / 0.55) } }
        add("sm_air", "Air pass", T, "Smooth") { sweepNoise(0.95, 64, 900.0, 1500.0, 0.8) { bell(it / 0.95) * 0.8 } }
        add("sm_cloth", "Cloth slide", T, "Smooth") { sweepNoise(0.6, 65, 600.0, 1000.0, 0.7) { bell(it / 0.6) * 0.9 } }
        add("sm_page", "Page whoosh", T, "Smooth") { sweepNoise(0.4, 66, 500.0, 3200.0, 1.0) { bell(it / 0.4) * 0.9 } }
        add("sm_deep", "Deep air", T, "Smooth") { sweepNoise(0.95, 67, 120.0, 520.0, 1.0) { bell(it / 0.95) * 1.1 } }
        add("sm_thump", "Soft thump", T, "Smooth") {
            layer(0.7, Pair(0.0, tone(0.7, { 85 - 25 * it }, { hit(it, 7.0) * 1.2 })), Pair(0.0, sweepNoise(0.5, 68, 200.0, 700.0, 1.0) { bell(it / 0.5) * 0.5 }))
        }
        add("sm_chime", "Whoosh and chime", T, "Smooth") {
            layer(1.6, Pair(0.0, sweepNoise(0.6, 69, 300.0, 2000.0, 1.2) { bell(it / 0.6) * 0.8 }), Pair(0.28, bellTone(880.0, 1.3, 3.2).g(0.35)))
        }
        add("sm_glass", "Glass swish", T, "Smooth") {
            layer(1.2, Pair(0.0, sweepNoise(0.5, 70, 3000.0, 1600.0, 2.0) { bell(it / 0.5) * 0.6 }), Pair(0.12, bellTone(1760.0, 1.0, 4.0).g(0.22)))
        }
        add("sm_bloom", "Soft bloom", T, "Smooth") {
            layer(1.4, Pair(0.0, tone(1.4, { 220.0 }, { bell(it / 1.4) * 0.5 })), Pair(0.0, tone(1.4, { 330.0 }, { bell(it / 1.4) * 0.35 })), Pair(0.0, tone(1.4, { 440.0 }, { bell(it / 1.4) * 0.25 })))
        }
        add("sm_double", "Double whoosh", T, "Smooth") {
            val w = sweepNoise(0.45, 71, 400.0, 2200.0, 1.2) { bell(it / 0.45) }
            layer(0.85, Pair(0.0, w), Pair(0.3, w.g(0.7)))
        }
        addLegacy("whoosh", "Whoosh", T, "Whooshes") { whoosh() }
        add("whoosh_fast", "Fast whoosh", T, "Whooshes") { noise(0.35, 11, { 0.02 + 0.4 * sin(PI * it / 0.35) }, { bell(it / 0.35) * 3.0 }) }
        add("whoosh_slow", "Slow whoosh", T, "Whooshes") { noise(1.4, 12, { 0.01 + 0.25 * sin(PI * it / 1.4) }, { bell(it / 1.4) * 3.0 }) }
        add("whoosh_deep", "Deep whoosh", T, "Whooshes") { noise(0.9, 13, { 0.006 + 0.06 * sin(PI * it / 0.9) }, { bell(it / 0.9) * 9.0 }) }
        add("swish_air", "Airy swish", T, "Whooshes") { noise(0.5, 14, { 0.15 + 0.25 * sin(PI * it / 0.5) }, { bell(it / 0.5) * 2.0 }, true) }
        add("swish_double", "Double swish", T, "Whooshes") {
            val w = noise(0.35, 15, { 0.02 + 0.4 * sin(PI * it / 0.35) }, { bell(it / 0.35) * 3.0 })
            layer(0.7, Pair(0.0, w), Pair(0.28, w.g(0.8)))
        }
        add("whoosh_rise", "Rising whoosh", T, "Whooshes") { noise(1.0, 16, { 0.01 + 0.5 * (it / 1.0).pow(2.0) }, { (it / 1.0).pow(1.6) * 3.0 }) }
        add("swoosh_cloth", "Cloth swoosh", T, "Whooshes") { noise(0.45, 17, { 0.08 + 0.12 * sin(PI * it / 0.45) }, { bell(it / 0.45) * 2.5 }, true) }

        add("riser_short", "Short riser", T, "Risers and drops") {
            layer(0.8, Pair(0.0, tone(0.8, { 200 * exp(it * 2.4) }, { (it / 0.8).pow(1.5) * 0.5 }, 0.3)), Pair(0.0, noise(0.8, 21, { 0.05 + 0.4 * it }, { (it / 0.8).pow(2.0) * 0.8 })))
        }
        add("riser_long", "Long riser", T, "Risers and drops") {
            layer(1.6, Pair(0.0, tone(1.6, { 120 * exp(it * 1.8) }, { (it / 1.6).pow(1.8) * 0.5 }, 0.3, 0.1)), Pair(0.0, noise(1.6, 22, { 0.03 + 0.5 * it / 1.6 }, { (it / 1.6).pow(2.2) * 0.9 })))
        }
        add("riser_tension", "Tension riser", T, "Risers and drops") {
            layer(1.5, Pair(0.0, tone(1.5, { 90 * exp(it * 1.4) }, { (it / 1.5).pow(1.4) * 0.45 }, 0.5, 0.3)), Pair(0.0, tone(1.5, { 93 * exp(it * 1.4) }, { (it / 1.5).pow(1.4) * 0.45 }, 0.5, 0.3)))
        }
        add("drop", "Drop", T, "Risers and drops") { tone(0.7, { 900 * exp(-it * 4.2) + 40 }, { exp(-it * 3.0) }, 0.2) }
        add("down_sweep", "Down sweep", T, "Risers and drops") { noise(0.9, 23, { 0.5 * exp(-it * 3.5) + 0.01 }, { (1 - it / 0.9).pow(1.5) * 3.0 }) }
        add("whistle_fall", "Falling whistle", T, "Risers and drops") { tone(0.9, { 300 + 1900 * exp(-it * 3.0) }, { (1 - it / 0.9) * 0.6 }) }
        add("reverse_cymbal", "Reverse cymbal", T, "Risers and drops") { noise(1.3, 24, { 0.45 }, { (it / 1.3).pow(3.0) * 1.5 }, true) }
        add("cymbal_swell", "Cymbal swell", T, "Risers and drops") { noise(1.2, 25, { 0.5 }, { bell(it / 1.2).pow(1.0) * 1.2 }, true) }

        add("boom", "Boom", T, "Hits") {
            layer(1.2, Pair(0.0, tone(1.2, { 60 - 15 * it }, { hit(it, 3.5) * 1.5 })), Pair(0.0, noise(1.2, 31, { 0.05 }, { hit(it, 6.0) * 3.0 })))
        }
        add("impact", "Impact", T, "Hits") {
            layer(0.9, Pair(0.0, tone(0.9, { 70.0 }, { hit(it, 6.0) * 1.5 })), Pair(0.0, noise(0.9, 32, { 0.5 }, { hit(it, 40.0) * 1.2 })), Pair(0.0, noise(0.9, 33, { 0.06 }, { hit(it, 5.0) * 2.0 })))
        }
        add("hit_deep", "Deep hit", T, "Hits") { tone(1.6, { 42 - 10 * it }, { hit(it, 2.5) * 1.6 }, 0.3) }
        add("punch", "Punch", T, "Hits") {
            layer(0.25, Pair(0.0, tone(0.25, { 50 + 80 * exp(-it * 40.0) }, { hit(it, 22.0) * 1.6 })), Pair(0.0, noise(0.25, 34, { 0.3 }, { hit(it, 90.0) * 0.8 })))
        }
        add("slam", "Slam", T, "Hits") {
            layer(0.7, Pair(0.0, noise(0.7, 35, { 0.3 }, { hit(it, 15.0) * 2.0 })), Pair(0.0, tone(0.7, { 60.0 }, { hit(it, 8.0) * 1.5 })))
        }
        add("hit_cinema", "Cinematic hit", T, "Hits") {
            layer(2.0, Pair(0.0, tone(2.0, { 45.0 }, { hit(it, 2.2) * 1.4 })), Pair(0.0, noise(2.0, 36, { 0.05 }, { hit(it, 4.0) * 2.5 })), Pair(0.02, bellTone(220.0, 2.0, 2.4).g(0.35)))
        }

        add("zap", "Zap", T, "Sci-fi and glitch") { tone(0.25, { 2500 * exp(-it * 10.0) + 200 }, { exp(-it * 8.0) }, 0.5) }
        add("laser", "Laser", T, "Sci-fi and glitch") { tone(0.4, { 1800 * exp(-it * 3.0) + 400 + 40 * sin(it * 120.0) }, { exp(-it * 5.0) }, 0.3) }
        add("warp", "Warp", T, "Sci-fi and glitch") {
            layer(1.0, Pair(0.0, tone(1.0, { 100 + 900 * bell(it) }, { bell(it) * 0.6 }, 0.4)), Pair(0.0, noise(1.0, 41, { 0.02 + 0.3 * bell(it) }, { bell(it) * 2.0 })))
        }
        add("power_up", "Power up", T, "Sci-fi and glitch") { tone(0.9, { 150 + 750 * (it / 0.9).pow(1.5) }, { (it / 0.9).pow(0.5) * exp(-it * 1.2) * 0.8 }, 0.5, 0.2) }
        add("power_down", "Power down", T, "Sci-fi and glitch") { tone(1.0, { 900 * exp(-it * 3.4) + 60 }, { exp(-it * 2.0) * 0.8 }, 0.5, 0.2) }
        add("glitch", "Glitch", T, "Sci-fi and glitch") {
            val r = java.util.Random(42)
            val parts = ArrayList<Pair<Double, FloatArray>>()
            for (c in 0 until 14) {
                val f = 300 + r.nextInt(3500).toDouble()
                parts.add(Pair(c * 0.028, tone(0.03, { f }, { 0.7 }, 0.6, 0.3)))
                if (c % 3 == 0) parts.add(Pair(c * 0.028, noise(0.03, 43L + c, { 0.7 }, { 0.8 }, true)))
            }
            layer(0.45, *parts.toTypedArray())
        }
        add("blip_digital", "Digital blips", T, "Sci-fi and glitch") {
            layer(0.4, *Array(4) { c -> Pair(c * 0.07, tone(0.05, { 700.0 + c * 350 }, { 0.8 }, 0.5)) })
        }
        add("data_burst", "Data burst", T, "Sci-fi and glitch") {
            val r = java.util.Random(44)
            layer(0.5, *Array(25) { c -> val f = 400 + r.nextInt(2400).toDouble(); Pair(c * 0.019, tone(0.018, { f }, { 0.6 }, 1.0, 0.5)) })
        }
        add("static_burst", "Static burst", T, "Sci-fi and glitch") {
            noise(0.5, 45, { 0.6 }, { t -> if (((t * 38).toInt() % 3) == 0) 0.2 else bell(t / 0.5) * 1.5 }, true)
        }

        add("sparkle", "Sparkle", T, "Magic and shine") {
            val r = java.util.Random(51)
            layer(1.1, *Array(22) { c ->
                val f = 3000 + r.nextInt(5000).toDouble()
                Pair(r.nextDouble() * 0.8, tone(0.25, { f }, { exp(-it * 18.0) * 0.5 }))
            })
        }
        add("chime_magic", "Magic chime", T, "Magic and shine") {
            val notes = doubleArrayOf(1046.5, 1318.5, 1568.0, 2093.0)
            layer(1.4, *Array(4) { c -> Pair(c * 0.09, bellTone(notes[c], 1.0, 4.5, doubleArrayOf(1.0, 2.0, 3.0)).g(0.7)) })
        }
        add("shimmer_glass", "Glass shimmer", T, "Magic and shine") {
            tone(1.6, { 2000.0 }, { exp(-it * 2.5) * (0.5 + 0.5 * sin(it * 40.0)) * 0.4 }, 0.8, 0.0).let { a ->
                val b = tone(1.6, { 3010.0 }, { exp(-it * 3.0) * (0.5 + 0.5 * sin(it * 33.0)) * 0.3 })
                layer(1.6, Pair(0.0, a), Pair(0.0, b))
            }
        }
        add("harp_sweep", "Harp sweep", T, "Magic and shine") {
            val notes = doubleArrayOf(392.0, 493.9, 587.3, 659.3, 784.0, 987.8, 1174.7, 1318.5)
            layer(1.5, *Array(8) { c -> Pair(c * 0.06, pluck(notes[c], 1.0, 4.0).g(0.6)) })
        }
        add("page_flip", "Page flip", T, "Paper and camera") {
            layer(0.5, Pair(0.0, noise(0.22, 61, { 0.2 }, { bell(it / 0.22) * 1.4 }, true)), Pair(0.2, noise(0.2, 62, { 0.3 }, { bell(it / 0.2) * 1.0 }, true)))
        }
        add("paper_swipe", "Paper swipe", T, "Paper and camera") { noise(0.3, 63, { 0.12 }, { bell(it / 0.3) * 1.6 }, true) }
        add("shutter", "Camera shutter", T, "Paper and camera") {
            layer(0.3, Pair(0.0, noise(0.04, 64, { 0.6 }, { hit(it, 80.0) * 1.5 }, true)), Pair(0.09, noise(0.05, 65, { 0.5 }, { hit(it, 70.0) * 1.2 }, true)), Pair(0.0, tone(0.1, { 1400.0 }, { hit(it, 60.0) * 0.3 })))
        }
        add("clack", "Clack", T, "Paper and camera") {
            layer(0.25, Pair(0.0, tone(0.06, { 1200.0 }, { hit(it, 110.0) })), Pair(0.1, tone(0.06, { 900.0 }, { hit(it, 110.0) * 0.9 })))
        }
        add("stinger_low", "Low stinger", T, "Hits") {
            layer(1.6, Pair(0.0, tone(1.6, { 82.0 }, { bell(it / 1.6) }, 0.5, 0.3)), Pair(0.0, tone(1.6, { 87.0 }, { bell(it / 1.6) }, 0.5, 0.3)))
        }

        // ---- scene sounds
        add("wind", "Wind", S, "Weather") { noise(4.0, 71, { 0.02 + 0.015 * sin(it * 1.5) + 0.01 * sin(it * 3.7) }, { (0.6 + 0.4 * sin(it * 1.1)) * 6.0 }) }
        add("wind_strong", "Strong wind", S, "Weather") { noise(4.0, 72, { 0.05 + 0.04 * sin(it * 2.1) }, { (0.7 + 0.3 * sin(it * 1.7)) * 4.0 }) }
        add("rain", "Rain", S, "Weather") { noise(4.0, 73, { 0.55 }, { 0.5 }, true) }
        add("rain_heavy", "Heavy rain", S, "Weather") { layer(4.0, Pair(0.0, noise(4.0, 74, { 0.7 }, { 0.8 }, true)), Pair(0.0, noise(4.0, 75, { 0.05 }, { 2.0 }))) }
        add("waves", "Sea waves", S, "Nature") { noise(5.0, 80, { 0.02 + 0.03 * bell((it % 5.0) / 5.0) }, { (0.2 + 0.8 * bell((it % 5.0) / 5.0)) * 5.0 }) }
        add("stream", "Stream", S, "Nature") {
            val a = noise(4.0, 81, { 0.3 }, { 0.6 + 0.4 * sin(it * 23.0) })
            val b = noise(4.0, 82, { 0.04 }, { 0.8 })
            FloatArray(a.size) { a[it] - b[it] }
        }
        add("birds", "Birds", S, "Nature") {
            val r = java.util.Random(83)
            layer(3.5, *Array(9) { c ->
                val f = 3000 + r.nextInt(2000).toDouble()
                Pair(r.nextDouble() * 3.2, tone(0.12, { f + 800 * sin(it * 90.0) }, { bell(it / 0.12) * 0.6 }))
            })
        }
        add("crickets", "Crickets", S, "Nature") {
            tone(3.0, { 4500.0 }, { (if ((it * 28).toInt() % 4 < 2) 0.5 else 0.0) * (if (it % 0.7 < 0.45) 1.0 else 0.0) })
        }
        add("owl", "Owl", S, "Nature") {
            layer(2.5, Pair(0.0, tone(0.5, { 420 - 40 * it }, { bell(it / 0.5) * 0.8 }, 0.4)), Pair(0.7, tone(0.7, { 400 - 50 * it }, { bell(it / 0.7) * 0.8 }, 0.4)))
        }
        add("wolf", "Wolf howl", S, "Nature") { tone(3.0, { 380 + 260 * bell(it / 3.0) + 6 * sin(it * 45.0) }, { bell(it / 3.0) * 0.7 }, 0.5, 0.2) }
        add("fire", "Fire crackle", S, "Fire") {
            layer(3.5, Pair(0.0, crackles(3.5, 84, 28.0, 0.5, 90.0, 1.0)), Pair(0.0, noise(3.5, 85, { 0.04 }, { 0.8 + 0.2 * sin(it * 7.0) })))
        }
        add("campfire", "Campfire", S, "Fire") {
            layer(4.0, Pair(0.0, crackles(4.0, 86, 9.0, 0.4, 70.0, 1.2)), Pair(0.0, noise(4.0, 87, { 0.03 }, { 1.4 + 0.4 * sin(it * 4.0) })))
        }

        add("sword", "Sword clash", S, "Battle") {
            layer(1.2, Pair(0.0, noise(0.12, 91, { 0.6 }, { hit(it, 40.0) * 1.5 }, true)), Pair(0.0, bellTone(2400.0, 1.2, 6.0, doubleArrayOf(1.0, 1.38, 2.0, 2.73)).g(0.6)))
        }
        add("sword_draw", "Drawing a sword", S, "Battle") {
            layer(0.9, Pair(0.0, noise(0.8, 92, { 0.2 + 0.4 * (it / 0.8) }, { bell(it / 0.8) * 1.6 }, true)), Pair(0.3, tone(0.6, { 4200.0 }, { exp(-it * 6.0) * 0.2 })))
        }
        add("arrow", "Arrow shot", S, "Battle") {
            layer(0.7, Pair(0.0, noise(0.35, 93, { 0.05 + 0.5 * (it / 0.35) }, { (it / 0.35).pow(1.2) * 2.0 }, true)), Pair(0.33, tone(0.2, { 200 - 60 * it }, { hit(it, 30.0) })))
        }
        add("cannon", "Cannon", S, "Battle") {
            layer(2.5, Pair(0.0, noise(2.5, 94, { 0.12 * exp(-it * 2.0) + 0.02 }, { hit(it, 3.0) * 5.0 })), Pair(0.0, tone(2.5, { 55 - 12 * it }, { hit(it, 3.5) * 1.5 })))
        }
        add("horse", "Horse gallop", S, "Battle") {
            val h = layer(0.15, Pair(0.0, noise(0.12, 97, { 0.12 }, { hit(it, 35.0) * 3.0 })), Pair(0.0, tone(0.12, { 150.0 }, { hit(it, 40.0) * 0.8 })))
            layer(3.0, *Array(12) { c -> Pair((c / 3) * 0.75 + (c % 3) * 0.13, h.g(if (c % 3 == 2) 1.0 else 0.7)) })
        }
        add("horn", "War horn", S, "Battle") {
            tone(2.0, { 196 + 2 * sin(it * 30.0) }, { (1 - exp(-it * 10.0)) * (if (it < 1.4) 1.0 else exp(-(it - 1.4) * 5.0)) * 0.6 }, 0.6, 0.4)
        }

        add("bell", "Church bell", S, "Bells and clocks") { bellTone(330.0, 4.0, 1.1, doubleArrayOf(0.5, 1.0, 1.2, 1.5, 2.0, 2.5, 3.0)) }
        add("bell_low", "Ominous bell", S, "Bells and clocks") { bellTone(130.0, 5.0, 0.8, doubleArrayOf(0.5, 1.0, 1.19, 1.56, 2.0, 2.74)) }
        add("gong", "Gong", S, "Bells and clocks") {
            layer(4.0, Pair(0.0, bellTone(110.0, 4.0, 0.9, doubleArrayOf(1.0, 1.56, 2.19, 2.71, 3.4))), Pair(0.0, noise(4.0, 100, { 0.4 }, { hit(it, 12.0) * 0.4 }, true)))
        }
        add("clock_tick", "Clock ticking", S, "Bells and clocks") {
            layer(4.0, *Array(4) { c -> Pair(c * 1.0, tone(0.05, { if (c % 2 == 0) 1800.0 else 1400.0 }, { hit(it, 120.0) })) })
        }
        add("clock_chime", "Clock chime", S, "Bells and clocks") {
            layer(5.0, *Array(3) { c -> Pair(c * 1.2, bellTone(660.0, 2.0, 2.2, doubleArrayOf(1.0, 2.0, 3.0))) })
        }
        add("heartbeat", "Heartbeat", S, "Bells and clocks") {
            val lub = tone(0.3, { 60 - 15 * it }, { hit(it, 14.0) * 1.5 })
            val beat = layer(0.9, Pair(0.0, lub), Pair(0.26, lub.g(0.7)))
            layer(3.0, Pair(0.0, beat), Pair(0.95, beat), Pair(1.9, beat))
        }

        add("door_creak", "Door creak", S, "Everyday") { tone(1.6, { 300 - 120 * bell(it / 1.6) + 40 * sin(it * 30.0) }, { bell(it / 1.6) * 0.5 }, 0.7, 0.5) }
        add("knock", "Knocking", S, "Everyday") {
            val k = layer(0.15, Pair(0.0, noise(0.1, 102, { 0.08 }, { hit(it, 55.0) * 4.0 })), Pair(0.0, tone(0.1, { 180.0 }, { hit(it, 50.0) })))
            layer(1.4, Pair(0.0, k), Pair(0.28, k), Pair(0.56, k))
        }
        add("typing", "Typing", S, "Everyday") { crackles(2.5, 103, 9.0, 0.55, 110.0, 1.2) }
        add("cash", "Cash register", S, "Everyday") {
            layer(1.5, Pair(0.0, crackles(0.3, 104, 25.0, 0.5, 60.0, 1.0)), Pair(0.25, bellTone(2600.0, 1.2, 5.0, doubleArrayOf(1.0, 1.5))))
        }
        add("whistle", "Whistle", S, "Everyday") {
            layer(0.9, Pair(0.0, tone(0.8, { 2800 + 120 * sin(it * 40.0) }, { bell(it / 0.8).pow(0.4) * 0.6 })), Pair(0.0, noise(0.8, 105, { 0.5 }, { bell(it / 0.8) * 0.15 }, true)))
        }
        add("applause", "Applause", S, "Crowd") { layer(4.0, Pair(0.0, crackles(4.0, 106, 320.0, 0.4, 150.0, 0.7)), Pair(0.0, noise(4.0, 107, { 0.4 }, { bell(it / 4.0).pow(0.3) * 0.3 }, true))) }
        add("drone", "Suspense drone", S, "Mood") {
            layer(4.0, Pair(0.0, tone(4.0, { 55.0 }, { bell(it / 4.0) * 0.6 }, 0.5, 0.3)), Pair(0.0, tone(4.0, { 58.0 }, { bell(it / 4.0) * 0.6 }, 0.5, 0.3)), Pair(0.0, tone(4.0, { 82.4 }, { bell(it / 4.0) * 0.3 }, 0.4)))
        }
        add("drone_dark", "Dark drone", S, "Mood") {
            layer(5.0, Pair(0.0, tone(5.0, { 41.0 }, { bell(it / 5.0) * 0.8 }, 0.6, 0.3)), Pair(0.0, tone(5.0, { 43.0 }, { bell(it / 5.0) * 0.8 }, 0.6, 0.3)), Pair(0.0, noise(5.0, 110, { 0.01 }, { bell(it / 5.0) * 4.0 })))
        }
        add("siren", "Siren", S, "Mood") { tone(3.0, { 800 + 250 * sin(it * 6.28) }, { 0.5 }, 0.3) }
        add("radio", "Radio static", S, "Mood") { noise(2.0, 111, { 0.5 }, { t -> (if (((t * 9).toInt() % 4) == 3) 0.1 else 0.5) }, true) }
        add("mic", "Mic crackle", S, "Mood") { layer(2.0, Pair(0.0, crackles(2.0, 112, 7.0, 0.4, 60.0, 1.5)), Pair(0.0, tone(2.0, { 100.0 }, { 0.05 }))) }
        add("scratch", "Record scratch", S, "Mood") {
            layer(0.7, Pair(0.0, tone(0.5, { 900 * exp(-it * 3.0) + 120 + 300 * sin(it * 40.0) }, { (1 - it / 0.5) * 0.5 }, 1.0, 0.8)), Pair(0.0, noise(0.5, 113, { 0.35 }, { (1 - it / 0.5) * 0.8 }, true)))
        }

        // ---- pop sounds (short)
        addLegacy("pop", "Pop", P, "Pops") { pop() }
        addLegacy("click", "Click", P, "Pops") { click() }
        addLegacy("ding", "Ding", P, "Pops") { ding() }
        addLegacy("thud", "Thud", P, "Pops") { thud() }
        add("bubble", "Bubble", P, "Pops") { tone(0.15, { 500 + 1500 * (it / 0.15).pow(0.7) }, { hit(it, 20.0) }) }
        add("bloop", "Bloop", P, "Pops") { tone(0.25, { 900 * exp(-it * 7.0) + 150 }, { hit(it, 12.0) }) }
        add("boing", "Boing", P, "Pops") { tone(0.5, { 300 + 100 * sin(it * 55.0) * exp(-it * 5.0) }, { hit(it, 6.0) }, 0.4) }
        add("blip", "Blip", P, "Pops") { tone(0.08, { 1500.0 }, { hit(it, 40.0) }, 0.3) }
        add("tick", "Tick", P, "Pops") { tone(0.03, { 3000.0 }, { hit(it, 250.0) }) }
        add("snap", "Snap", P, "Pops") { noise(0.06, 121, { 0.6 }, { hit(it, 100.0) * 1.5 }, true) }
        add("coin", "Coin", P, "Pops") { layer(0.7, Pair(0.0, tone(0.08, { 988.0 }, { hit(it, 12.0) }, 0.5)), Pair(0.08, tone(0.6, { 1319.0 }, { hit(it, 6.0) }, 0.5))) }
        add("chime", "Chime", P, "Pops") { bellTone(1318.5, 1.0, 5.0, doubleArrayOf(1.0, 2.0, 3.0)) }
        add("pluck", "Pluck", P, "Pops") { pluck(523.0, 0.5, 8.0) }
        add("notify", "Notification", P, "Pops") { layer(0.6, Pair(0.0, tone(0.15, { 880.0 }, { hit(it, 14.0) }, 0.3)), Pair(0.13, tone(0.4, { 1320.0 }, { hit(it, 8.0) }, 0.3))) }
        add("success", "Success", P, "Pops") {
            val notes = doubleArrayOf(523.0, 659.0, 784.0, 1047.0)
            layer(1.0, *Array(4) { c -> Pair(c * 0.1, pluck(notes[c], 0.6, 6.0).g(0.7)) })
        }
        add("error", "Error buzz", P, "Pops") { tone(0.4, { 150.0 }, { if (it < 0.35) 0.6 else 0.0 }, 0.8, 0.6) }
        add("pop_cartoon", "Cartoon pop", P, "Pops") { layer(0.3, Pair(0.0, tone(0.12, { 800 * exp(-it * 25.0) + 200 }, { hit(it, 30.0) })), Pair(0.0, noise(0.04, 122, { 0.6 }, { hit(it, 100.0) }, true))) }


        // ---- redone, more lifelike scene sounds
        add("thunder", "Thunder", S, "Weather") { thunder(76, 4.0, 0.035, 6, 1.1, true, 0.12) }
        add("thunder_far", "Distant thunder", S, "Weather") { thunder(77, 5.0, 0.016, 5, 0.8, false, 0.6) }
        add("thunder_crack", "Thunder crack", S, "Weather") { thunder(78, 3.2, 0.05, 3, 1.6, true, 0.05) }
        for (k in 0 until 5) {
            add("thunder_v${k + 1}", "Thunder ${k + 1}", S, "More thunder") {
                thunder(640L + k, 3.5 + k * 0.4, 0.015 + 0.01 * k, 4 + k, 0.8 + k * 0.2, k % 2 == 0, 0.1 + 0.15 * k)
            }
        }
        add("drip", "Water drops", S, "Nature") { dripping(120, 3.0, 0.55, 900.0, 1900.0, true) }
        for (k in 0 until 5) {
            add("drip_v${k + 1}", "Water drops ${k + 1}", S, "More water") {
                dripping(130L + k, 3.5, 0.3 + k * 0.25, 700.0 + k * 150, 1500.0 + k * 400, k != 1)
            }
        }
        add("drum_war", "War drum", S, "Battle") {
            val d = drumHit(52.0, 4.5, 1.2)
            layer(3.6, Pair(0.0, d), Pair(1.0, d.g(0.85)), Pair(1.5, d.g(0.95)), Pair(2.4, d), Pair(2.9, d.g(0.8)))
        }
        add("drum_march", "Marching drums", S, "Battle") {
            val d = layer(0.2, Pair(0.0, resNoise(0.12, 96, 1800.0, 1.0) { hit(it, 38.0) * 2.0 }), Pair(0.0, tone(0.12, { 170.0 }, { hit(it, 40.0) * 0.8 })))
            layer(4.2, *Array(16) { c -> Pair(c * 0.25, d.g(if (c % 4 == 0) 1.0 else 0.6)) })
        }
        for (k in 0 until 6) {
            val f = 40.0 + k * 9
            add("drums_v${k + 1}", "Drums ${k + 1}", S, "More drums") {
                val d = drumHit(f, 4.0 + k * 0.6, 1.0)
                val gap = 0.45 + (k % 3) * 0.2
                val count = (4.0 / gap).toInt()
                layer(4.6, *Array(count) { c -> Pair(c * gap + (if (k >= 3 && c % 2 == 1) -0.12 else 0.0).coerceAtLeast(0.0), d.g(if (c % 4 == 0) 1.0 else 0.7)) })
            }
        }
        add("chains", "Chains", S, "Battle") { chainsSound(98, 2.6, 9, 1.0, true) }
        for (k in 0 until 4) {
            add("chains_v${k + 1}", "Chains ${k + 1}", S, "More chains") { chainsSound(150L + k, 3.0, 5 + k * 3, 0.8 + k * 0.15, k % 2 == 0) }
        }
        add("steps", "Footsteps", S, "Everyday") { walk(6, 0.52, 0, 101) }
        add("steps_gravel", "Footsteps on gravel", S, "Everyday") { walk(6, 0.55, 1, 102) }
        add("steps_wood", "Footsteps on wood", S, "Everyday") { walk(6, 0.5, 2, 103) }
        add("steps_grass", "Footsteps on grass", S, "Everyday") { walk(6, 0.58, 3, 104) }
        add("steps_run", "Running", S, "Everyday") { walk(10, 0.28, 0, 105) }
        add("steps_run_gravel", "Running on gravel", S, "Everyday") { walk(10, 0.29, 1, 106) }
        for (k in 0 until 4) {
            add("steps_v${k + 1}", "Footsteps ${k + 1}", S, "More footsteps") { walk(5 + k, 0.45 + k * 0.1, k, 160L + k) }
        }
        add("crowd", "Crowd murmur", S, "Crowd") { babble(108, 4.0, 12, 110.0, 230.0, 0.22, 1.0, false, false) }
        add("crowd_v1", "Crowd 1 (talking)", S, "More crowd") { babble(171, 4.0, 14, 110.0, 240.0, 0.24, 1.0, false, false) }
        add("crowd_v2", "Crowd 2 (busy market)", S, "More crowd") { babble(172, 4.0, 22, 120.0, 260.0, 0.2, 1.15, false, false) }
        add("crowd_v3", "Crowd 3 (cheering)", S, "More crowd") { babble(173, 4.0, 18, 130.0, 260.0, 0.45, 1.2, true, true) }
        add("crowd_v4", "Crowd 4 (angry mob)", S, "More crowd") { babble(174, 4.0, 20, 90.0, 180.0, 0.3, 0.85, true, true) }

        // ---- many more sounds, made from families of settings
        for (k in 0 until 12) {
            val len = 0.25 + k * 0.1
            val open = 0.03 + (k % 4) * 0.12
            add("whoosh_v${k + 1}", "Whoosh ${k + 1}", T, "More whooshes") {
                noise(len, 300L + k, { 0.008 + open * sin(PI * it / len) }, { bell(it / len) * (2.5 + k % 3) })
            }
        }
        for (k in 0 until 8) {
            val len = 0.2 + k * 0.07
            add("swish_v${k + 1}", "Swish ${k + 1}", T, "More swishes") {
                noise(len, 330L + k, { 0.1 + 0.04 * k + 0.1 * sin(PI * it / len) }, { bell(it / len) * 1.8 }, true)
            }
        }
        for (k in 0 until 8) {
            val len = 0.5 + k * 0.18
            val f0 = 80.0 + k * 35
            add("riser_v${k + 1}", "Riser ${k + 1}", T, "More risers") {
                layer(
                    len,
                    Pair(0.0, tone(len, { f0 * exp(it / len * (2.0 + k * 0.15)) }, { (it / len).pow(1.5) * 0.5 }, 0.3)),
                    Pair(0.0, noise(len, 340L + k, { 0.04 + 0.4 * it / len }, { (it / len).pow(2.0) * 0.7 }))
                )
            }
        }
        for (k in 0 until 6) {
            val len = 0.5 + k * 0.1
            add("fall_v${k + 1}", "Falling ${k + 1}", T, "More drops") {
                tone(len, { (700.0 + k * 150) * exp(-it * (3.0 + k * 0.4)) + 40 }, { exp(-it * 2.5) }, 0.2)
            }
        }
        for (k in 0 until 8) {
            val len = 1.0 + k * 0.12
            add("hit_v${k + 1}", "Hit ${k + 1}", T, "More hits") {
                layer(
                    len,
                    Pair(0.0, tone(len, { 38.0 + k * 7 - 8 * it }, { hit(it, 2.5 + k * 0.5) * 1.5 })),
                    Pair(0.0, noise(len, 360L + k, { 0.04 + k * 0.01 }, { hit(it, 5.0 + k) * 2.5 }))
                )
            }
        }
        for (k in 0 until 8) {
            val len = 0.2 + k * 0.04
            add("zap_v${k + 1}", "Zap ${k + 1}", T, "More zaps") {
                tone(len, { (1200.0 + k * 350) * exp(-it * 8.0) + 200 }, { exp(-it * (6.0 + k)) }, 0.5)
            }
        }
        for (k in 0 until 8) {
            add("glitch_v${k + 1}", "Glitch ${k + 1}", T, "More glitches") {
                val r = java.util.Random(500L + k)
                val parts = ArrayList<Pair<Double, FloatArray>>()
                for (c in 0 until 10 + k) {
                    val f = 250 + r.nextInt(3800).toDouble()
                    parts.add(Pair(c * (0.02 + 0.004 * k), tone(0.025, { f }, { 0.7 }, 0.6, 0.3)))
                }
                layer(0.6 + k * 0.05, *parts.toTypedArray())
            }
        }
        for (k in 0 until 6) {
            add("sparkle_v${k + 1}", "Sparkle ${k + 1}", T, "More sparkles") {
                val r = java.util.Random(520L + k)
                layer(
                    1.0 + k * 0.1,
                    *Array(14 + k * 4) { _ ->
                        val f = 2500 + r.nextInt(6000).toDouble()
                        Pair(r.nextDouble() * (0.7 + k * 0.1), tone(0.22, { f }, { exp(-it * 16.0) * 0.5 }))
                    }
                )
            }
        }
        for (k in 0 until 8) {
            val scale = if (k % 2 == 0) doubleArrayOf(1.0, 1.25, 1.5, 2.0) else doubleArrayOf(1.0, 1.2, 1.5, 1.8, 2.0)
            val base = 440.0 * 2.0.pow(k / 12.0)
            add("arp_v${k + 1}", "Magic arp ${k + 1}", T, "Magic arps") {
                layer(1.4, *Array(scale.size) { c -> Pair(c * 0.08, pluck(base * scale[c], 1.0, 5.0).g(0.6)) })
            }
        }
        for (k in 0 until 6) {
            val len = 0.25 + k * 0.08
            add("digi_v${k + 1}", "Digital sweep ${k + 1}", T, "Digital sweeps") {
                tone(len, { 200.0 + k * 300 + 3000 * (it / len) }, { bell(it / len) * 0.6 }, 1.0, 0.5)
            }
        }

        // ---- more scene sounds
        for (k in 0 until 5) {
            val len = 3.0 + k * 0.5
            add("wind_v${k + 1}", "Wind ${k + 1}", S, "More wind") {
                noise(len, 600L + k, { 0.012 + 0.01 * k + 0.01 * sin(it * (1.0 + k * 0.5)) }, { (0.6 + 0.4 * sin(it * (0.8 + k * 0.3))) * (4.0 + k) })
            }
        }
        for (k in 0 until 4) {
            add("rain_v${k + 1}", "Rain ${k + 1}", S, "More rain") {
                layer(
                    4.0,
                    Pair(0.0, noise(4.0, 620L + k, { 0.3 + 0.12 * k }, { 0.4 + 0.1 * k }, true)),
                    Pair(0.0, noise(4.0, 630L + k, { 0.05 }, { 0.5 + 0.4 * k }))
                )
            }
        }
        for (k in 0 until 4) {
            add("fire_v${k + 1}", "Fire ${k + 1}", S, "More fire") {
                layer(
                    3.5,
                    Pair(0.0, crackles(3.5, 650L + k, 8.0 + k * 12, 0.5, 80.0, 1.0)),
                    Pair(0.0, noise(3.5, 660L + k, { 0.04 }, { 0.6 + 0.2 * k }))
                )
            }
        }
        for (k in 0 until 3) {
            val period = 4.0 + k
            add("waves_v${k + 1}", "Waves ${k + 1}", S, "More sea") {
                noise(5.0, 670L + k, { 0.015 + 0.01 * k + 0.03 * bell((it % period) / period) }, { (0.2 + 0.8 * bell((it % period) / period)) * 5.0 })
            }
        }
        for (k in 0 until 5) {
            add("birds_v${k + 1}", "Birds ${k + 1}", S, "More birds") {
                val r = java.util.Random(680L + k)
                layer(
                    3.5,
                    *Array(6 + k * 2) { _ ->
                        val f = 2500 + r.nextInt(2500).toDouble()
                        val d = 0.08 + r.nextDouble() * 0.08
                        Pair(r.nextDouble() * 3.2, tone(d, { f + 700 * sin(it * (60.0 + k * 20)) }, { bell(it / d) * 0.6 }))
                    }
                )
            }
        }
        for (k in 0 until 3) {
            add("crickets_v${k + 1}", "Crickets ${k + 1}", S, "More night") {
                tone(3.0, { 3800.0 + k * 500 }, { (if ((it * (24 + k * 6)).toInt() % 4 < 2) 0.5 else 0.0) * (if (it % 0.8 < 0.5) 1.0 else 0.0) })
            }
        }
        run {
            val bases = doubleArrayOf(220.0, 262.0, 330.0, 392.0, 523.0, 660.0)
            for (k in 0 until 6) {
                add("bell_v${k + 1}", "Bell ${k + 1}", S, "More bells") { bellTone(bases[k], 3.5, 1.2 + k * 0.3, doubleArrayOf(0.5, 1.0, 1.2, 1.5, 2.0, 2.5)) }
            }
            val gongs = doubleArrayOf(80.0, 110.0, 150.0)
            for (k in 0 until 3) {
                add("gong_v${k + 1}", "Gong ${k + 1}", S, "More bells") { bellTone(gongs[k], 4.0, 0.9, doubleArrayOf(1.0, 1.56, 2.19, 2.71, 3.4)) }
            }
            val drones = doubleArrayOf(41.0, 55.0, 65.0, 73.0, 98.0)
            for (k in 0 until 5) {
                add("drone_v${k + 1}", "Drone ${k + 1}", S, "More drones") {
                    layer(
                        4.5,
                        Pair(0.0, tone(4.5, { drones[k] }, { bell(it / 4.5) * 0.7 }, 0.5, 0.3)),
                        Pair(0.0, tone(4.5, { drones[k] * 1.01 }, { bell(it / 4.5) * 0.7 }, 0.5, 0.3)),
                        Pair(0.0, tone(4.5, { drones[k] * 1.5 }, { bell(it / 4.5) * 0.3 }, 0.3))
                    )
                }
            }
        }
        for (k in 0 until 3) {
            add("whistle_v${k + 1}", "Whistle ${k + 1}", S, "More whistles and sirens") {
                tone(0.8 + k * 0.2, { 2200.0 + k * 500 + 100 * sin(it * 40.0) }, { bell(it / (0.8 + k * 0.2)).pow(0.4) * 0.6 })
            }
            add("siren_v${k + 1}", "Siren ${k + 1}", S, "More whistles and sirens") {
                tone(3.0, { 600.0 + k * 150 + 250 * sin(it * (4.0 + k * 2)) }, { 0.5 }, 0.3)
            }
        }

        // ---- more pop sounds
        for (k in 0 until 6) {
            add("bubble_v${k + 1}", "Bubble ${k + 1}", P, "More pops") {
                tone(0.12 + k * 0.02, { 400.0 + k * 150 + 1500 * (it / 0.15).pow(0.7) }, { hit(it, 20.0) })
            }
        }
        for (k in 0 until 8) {
            val note = 330.0 * 2.0.pow(k / 8.0)
            add("pluck_v${k + 1}", "Pluck ${k + 1}", P, "More pops") { pluck(note, 0.5, 7.0) }
        }
        for (k in 0 until 6) {
            add("blip_v${k + 1}", "Blip ${k + 1}", P, "More pops") { tone(0.07, { 900.0 + k * 300 }, { hit(it, 40.0) }, 0.3) }
        }
        for (k in 0 until 4) {
            add("tick_v${k + 1}", "Tick ${k + 1}", P, "More pops") { tone(0.03, { 2000.0 + k * 600 }, { hit(it, 250.0) }) }
            add("snap_v${k + 1}", "Snap ${k + 1}", P, "More pops") { noise(0.06, 760L + k, { 0.4 + 0.1 * k }, { hit(it, 100.0) * 1.5 }, true) }
            add("bloop_v${k + 1}", "Bloop ${k + 1}", P, "More pops") { tone(0.25, { (700.0 + k * 200) * exp(-it * 7.0) + 150 }, { hit(it, 12.0) }) }
        }
        for (k in 0 until 6) {
            add("chime_v${k + 1}", "Chime ${k + 1}", P, "More pops") { bellTone(660.0 * 2.0.pow(k / 6.0), 1.0, 5.0, doubleArrayOf(1.0, 2.0, 3.0)) }
        }
        for (k in 0 until 3) {
            add("boing_v${k + 1}", "Boing ${k + 1}", P, "More pops") { tone(0.5, { 250.0 + k * 80 + 100 * sin(it * (45.0 + k * 10)) * exp(-it * 5.0) }, { hit(it, 6.0) }, 0.4) }
            add("coin_v${k + 1}", "Coin ${k + 1}", P, "More pops") {
                layer(0.7, Pair(0.0, tone(0.08, { 880.0 + k * 150 }, { hit(it, 12.0) }, 0.5)), Pair(0.08, tone(0.6, { 1175.0 + k * 200 }, { hit(it, 6.0) }, 0.5)))
            }
        }
    }

    // ------------------------------------------------------------------ the first five sounds (kept exactly as they were)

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
