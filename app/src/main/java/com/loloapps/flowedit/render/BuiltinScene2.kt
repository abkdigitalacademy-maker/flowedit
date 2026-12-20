package com.loloapps.flowedit.render

import com.loloapps.flowedit.SoundKind
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Build 59: about 270 more scene sounds (impacts, explosions, risers, whooshes, tech, machines, sirens, vehicles, crowds, horror, battle, body, magic, sci-fi). */
internal fun BuiltinSounds.registerScene2() {
    val sk = SoundKind.SCENE
    var seedCounter = 40000L
    fun nx(): Long { seedCounter += 41; return seedCounter }
    fun sc(id: String, label: String, group: String, make: () -> FloatArray) =
        add("s2_$id", label, sk, group) { seedCounter = (id.hashCode().toLong() and 0xFFFFFFL) + 500000L; make() }

    fun tick(sd: Long, f: Double): FloatArray = resNoise(0.05, sd, f, 3.0) { hit(it, 110.0) * 2.0 }
    fun thud(low: Double, sd: Long): FloatArray = layer(
        0.6,
        Pair(0.0, tone(0.4, { low * (1.0 - 0.5 * it / 0.4) }, { hit(it, 16.0) * 1.3 })),
        Pair(0.0, resNoise(0.2, sd, 300.0, 1.0) { hit(it, 25.0) * 2.5 })
    )
    fun rocks(sec: Double, sd: Long, count: Int, k: Double, lvl: Double): FloatArray {
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) {
            val kk = k * (0.5 + r.nextDouble())
            val dd = 14.0 + r.nextDouble() * 26.0
            val lv = lvl * (0.3 + r.nextDouble())
            parts.add(Pair(r.nextDouble() * (sec - 0.3), noise(0.25, sd + c, { kk }, { hit(it, dd) * lv })))
        }
        return layer(sec, *parts.toTypedArray())
    }
    fun pulses(count: Int, gap: Double, one: FloatArray, fade: Double = 1.0): FloatArray {
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) parts.add(Pair(c * gap, one.g(1.0 - (1.0 - fade) * c / count.coerceAtLeast(1))))
        return layer(count * gap + one.size.toDouble() / BuiltinSounds.RATE, *parts.toTypedArray())
    }
    fun twinkles(sec: Double, sd: Long, count: Int, lo: Double, hi: Double): FloatArray {
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) {
            val f = lo + r.nextDouble() * (hi - lo)
            parts.add(Pair(r.nextDouble() * (sec - 0.6), bellTone(f, 0.6, 9.0, doubleArrayOf(1.0, 2.0, 3.01)).g(0.3 + r.nextDouble() * 0.5)))
        }
        return layer(sec, *parts.toTypedArray())
    }
    fun drone(sec: Double, f: Double, detune: Double, h2: Double): FloatArray = layer(
        sec,
        Pair(0.0, tone(sec, { f }, { 0.5 }, h2, h2 * 0.5)),
        Pair(0.0, tone(sec, { f * (1.0 + detune) }, { 0.5 }, h2, h2 * 0.5)),
        Pair(0.0, tone(sec, { f * (1.0 - detune) }, { 0.4 }, h2, h2 * 0.5))
    )
    fun arp(notes: DoubleArray, gap: Double, ring: Double): FloatArray {
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for ((i, f) in notes.withIndex()) parts.add(Pair(i * gap, bellTone(f, ring, 6.0, doubleArrayOf(1.0, 2.0, 3.0, 4.2)).g(0.8)))
        return layer(notes.size * gap + ring, *parts.toTypedArray())
    }
    fun beep(f: Double, on: Double): FloatArray = tone(on, { f }, { 0.6 * (if (it < 0.01) it / 0.01 else if (it > on - 0.01) (on - it) / 0.01 else 1.0) }, 0.3, 0.15)
    fun beeps(f: Double, on: Double, off: Double, count: Int): FloatArray {
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) parts.add(Pair(c * (on + off), beep(f, on)))
        return layer(count * (on + off) + 0.05, *parts.toTypedArray())
    }
    fun swoosh(sec: Double, sd: Long, f0: Double, f1: Double, q: Double, lvl: Double): FloatArray =
        sweepNoise(sec, sd, f0, f1, q) { bell(it / sec) * lvl }
    fun engine(sec: Double, f: Double, rough: Double, lvl: Double): FloatArray = layer(
        sec,
        Pair(0.0, tone(sec, { f * (1.0 + rough * sin(it * 6.0)) }, { 0.6 + 0.3 * sin(it * f * 0.5) }, 0.8, 0.6)),
        Pair(0.0, noise(sec, f.toLong() + 5, { 0.05 }, { lvl }))
    )

    // ---------------------------------------------------------------- IMPACTS (34)
    class Im(val id: String, val label: String, val f: Double, val drop: Double, val decay: Double, val k: Double, val nl: Double, val ringF: Double, val ringD: Double, val tail: Double)
    val impacts = listOf(
        Im("punch", "Punch", 90.0, 0.8, 22.0, 0.15, 1.0, 0.0, 0.0, 0.0),
        Im("punch_hard", "Hard punch", 70.0, 1.0, 16.0, 0.2, 1.5, 0.0, 0.0, 0.0),
        Im("kick", "Kick", 60.0, 1.2, 14.0, 0.1, 0.6, 0.0, 0.0, 0.0),
        Im("slap", "Slap", 200.0, 0.3, 40.0, 0.5, 2.0, 0.0, 0.0, 0.0),
        Im("body", "Body hit", 80.0, 0.6, 20.0, 0.12, 1.2, 0.0, 0.0, 0.0),
        Im("wood", "Wood hit", 180.0, 0.3, 30.0, 0.3, 1.0, 400.0, 14.0, 0.0),
        Im("wood_heavy", "Heavy wood hit", 110.0, 0.4, 18.0, 0.25, 1.3, 250.0, 10.0, 0.1),
        Im("metal", "Metal hit", 220.0, 0.2, 25.0, 0.5, 1.0, 900.0, 6.0, 0.0),
        Im("metal_clang", "Metal clang", 180.0, 0.2, 20.0, 0.5, 1.2, 500.0, 3.0, 0.2),
        Im("anvil", "Anvil strike", 160.0, 0.2, 22.0, 0.5, 1.2, 1100.0, 2.5, 0.2),
        Im("stone", "Stone hit", 120.0, 0.3, 28.0, 0.25, 1.4, 0.0, 0.0, 0.0),
        Im("rock_smash", "Rock smash", 70.0, 0.6, 12.0, 0.3, 2.5, 0.0, 0.0, 0.2),
        Im("boom", "Boom hit", 45.0, 1.0, 5.0, 0.05, 0.8, 0.0, 0.0, 0.6),
        Im("sub", "Sub drop", 32.0, 1.5, 3.0, 0.03, 0.5, 0.0, 0.0, 0.5),
        Im("cinematic", "Cinematic hit", 55.0, 1.0, 4.0, 0.1, 1.0, 110.0, 1.5, 1.0),
        Im("deep", "Deep impact", 40.0, 1.2, 4.0, 0.06, 1.0, 80.0, 2.0, 0.8),
        Im("tap", "Tiny tap", 600.0, 0.1, 80.0, 0.6, 0.5, 0.0, 0.0, 0.0),
        Im("bang", "Bang", 100.0, 0.7, 10.0, 0.4, 2.0, 0.0, 0.0, 0.3),
        Im("slam_echo", "Slam with echo", 70.0, 0.8, 9.0, 0.2, 1.8, 0.0, 0.0, 0.8),
        Im("crate", "Crate crash", 130.0, 0.4, 14.0, 0.4, 2.5, 0.0, 0.0, 0.1),
        Im("table", "Table slam", 100.0, 0.5, 16.0, 0.3, 1.8, 0.0, 0.0, 0.1),
        Im("floor", "Falling on the floor", 75.0, 0.7, 12.0, 0.15, 1.3, 0.0, 0.0, 0.0),
        Im("thump", "Thump", 70.0, 0.9, 18.0, 0.1, 0.6, 0.0, 0.0, 0.0),
        Im("pot", "Pot dropped", 300.0, 0.2, 18.0, 0.5, 1.0, 700.0, 5.0, 0.2)
    )
    for (im in impacts) {
        val sd = nx()
        sc("imp_${im.id}", im.label, "Impacts") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, tone(1.0, { im.f * (1.0 + im.drop * exp(-it * 28.0)) }, { hit(it, im.decay) * 1.5 }, 0.2)))
            parts.add(Pair(0.0, noise(0.5, sd, { im.k }, { hit(it, im.decay * 2.0) * im.nl }, im.k > 0.3)))
            if (im.ringF > 0.0) parts.add(Pair(0.0, bellTone(im.ringF, 1.5, im.ringD, doubleArrayOf(1.0, 1.59, 2.14, 2.65)).g(0.5)))
            val m = layer(1.4, *parts.toTypedArray())
            if (im.tail > 0.0) echoes(m, im.tail, Pair(0.12, 0.35), Pair(0.26, 0.2), Pair(0.42, 0.1)) else m
        }
    }
    sc("imp_glass", "Glass breaking", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, noise(0.3, sd, { 0.7 }, { hit(it, 14.0) * 1.8 }, true)))
        for (c in 0 until 14) parts.add(Pair(0.02 + r.nextDouble() * 0.6, bellTone(2500.0 + r.nextDouble() * 4000.0, 0.25, 16.0, doubleArrayOf(1.0, 2.2)).g(0.2 + r.nextDouble() * 0.4)))
        layer(1.2, *parts.toTypedArray())
    }
    sc("imp_glass_big", "Window shattering", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, noise(0.5, sd, { 0.6 }, { hit(it, 8.0) * 2.0 }, true)))
        for (c in 0 until 30) parts.add(Pair(0.02 + r.nextDouble() * 1.2, bellTone(2000.0 + r.nextDouble() * 5000.0, 0.25, 16.0, doubleArrayOf(1.0, 2.2)).g(0.15 + r.nextDouble() * 0.4)))
        layer(1.8, *parts.toTypedArray())
    }
    sc("imp_bottle", "Bottle smashing", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, noise(0.2, sd, { 0.5 }, { hit(it, 20.0) * 1.6 }, true)))
        for (c in 0 until 10) parts.add(Pair(0.02 + r.nextDouble() * 0.5, bellTone(1800.0 + r.nextDouble() * 3000.0, 0.25, 15.0, doubleArrayOf(1.0, 2.3)).g(0.2 + r.nextDouble() * 0.4)))
        layer(1.0, *parts.toTypedArray())
    }
    sc("imp_plate", "Plate smashing", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, thud(150.0, sd).g(0.6)))
        for (c in 0 until 12) parts.add(Pair(0.03 + r.nextDouble() * 0.5, bellTone(1500.0 + r.nextDouble() * 2500.0, 0.3, 12.0, doubleArrayOf(1.0, 2.1)).g(0.2 + r.nextDouble() * 0.4)))
        layer(1.0, *parts.toTypedArray())
    }
    sc("imp_metal_crash", "Metal crash", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        parts.add(Pair(0.0, noise(0.6, sd, { 0.4 }, { hit(it, 6.0) * 2.0 }, true)))
        for (c in 0 until 12) parts.add(Pair(r.nextDouble() * 0.9, bellTone(300.0 + r.nextDouble() * 1500.0, 0.8, 5.0, doubleArrayOf(1.0, 1.59, 2.14, 2.65)).g(0.2 + r.nextDouble() * 0.4)))
        layer(2.0, *parts.toTypedArray())
    }
    sc("imp_cans", "Cans falling", "Impacts") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 8) parts.add(Pair(c * 0.13 + r.nextDouble() * 0.08, bellTone(900.0 + r.nextDouble() * 900.0, 0.4, 14.0, doubleArrayOf(1.0, 1.8, 2.6)).g(0.4 + r.nextDouble() * 0.5)))
        layer(1.8, *parts.toTypedArray())
    }
    sc("imp_door_kick", "Door kicked", "Impacts") { layer(1.0, Pair(0.0, thud(100.0, nx()).g(1.3)), Pair(0.0, rocks(0.8, nx(), 8, 0.5, 0.6)), Pair(0.05, tick(nx(), 1500.0))) }
    sc("imp_tree_fall", "Tree falling", "Impacts") {
        val sd = nx()
        layer(5.0, Pair(0.0, crackles(2.0, sd, 30.0, 0.5, 60.0, 1.4)), Pair(1.5, noise(2.0, sd + 1, { 0.1 }, { bell(it / 2.0) * 1.5 })), Pair(3.2, thud(50.0, sd + 2).g(1.5)), Pair(3.4, rocks(1.5, sd + 3, 10, 0.3, 0.8)))
    }
    sc("imp_heavy_drop", "Heavy object dropped", "Impacts") { echoes(thud(55.0, nx()).g(1.5), 0.6, Pair(0.1, 0.3), Pair(0.25, 0.15)) }

    // ---------------------------------------------------------------- EXPLOSIONS (18)
    class Ex(val id: String, val label: String, val sec: Double, val low: Double, val crack: Double, val rumble: Double, val debris: Int, val tail: Double)
    val blasts = listOf(
        Ex("small", "Small explosion", 1.6, 0.25, 1.0, 0.5, 4, 0.2),
        Ex("medium", "Explosion", 2.4, 0.15, 1.5, 1.0, 10, 0.4),
        Ex("big", "Big explosion", 3.2, 0.1, 2.0, 1.6, 18, 0.6),
        Ex("huge", "Huge explosion", 4.5, 0.06, 2.5, 2.2, 26, 0.9),
        Ex("far", "Distant explosion", 3.5, 0.03, 0.0, 1.2, 6, 0.8),
        Ex("bomb", "Bomb blast", 3.0, 0.1, 2.2, 1.5, 14, 0.5),
        Ex("grenade", "Blast", 1.8, 0.3, 1.8, 0.6, 6, 0.3),
        Ex("cannon", "Cannon shot", 2.0, 0.12, 1.5, 0.8, 2, 0.6),
        Ex("building", "Building explosion", 4.0, 0.08, 1.8, 1.8, 30, 0.7),
        Ex("car", "Car explosion", 2.8, 0.15, 1.6, 1.2, 12, 0.4),
        Ex("gas", "Gas explosion", 3.0, 0.07, 1.0, 1.6, 8, 0.5),
        Ex("volcano", "Volcano blast", 5.0, 0.04, 1.2, 2.4, 24, 1.0)
    )
    for (ex in blasts) {
        val sd = nx()
        sc("boom_${ex.id}", ex.label, "Explosions") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, noise(ex.sec, sd, { ex.low }, { hit(it, 1.8 / ex.sec * 3.0) * 4.0 })))
            if (ex.crack > 0.0) parts.add(Pair(0.0, noise(0.4, sd + 1, { 0.6 }, { hit(it, 12.0) * ex.crack * 2.0 }, true)))
            parts.add(Pair(0.0, tone(ex.sec, { 45.0 - 10.0 * it / ex.sec }, { hit(it, 1.2) * ex.rumble })))
            if (ex.debris > 0) parts.add(Pair(0.25, rocks(ex.sec, sd + 2, ex.debris, 0.4, 0.8)))
            val m = layer(ex.sec, *parts.toTypedArray())
            if (ex.tail > 0.0) echoes(m, ex.tail, Pair(0.2, 0.3), Pair(0.45, 0.18)) else m
        }
    }
    sc("boom_firework", "Firework boom", "Explosions") { layer(2.5, Pair(0.0, thud(70.0, nx()).g(1.3)), Pair(0.1, crackles(2.0, nx(), 60.0, 0.7, 120.0, 0.9)), Pair(0.0, noise(0.6, nx(), { 0.15 }, { hit(it, 6.0) * 1.2 }))) }
    sc("boom_firework_rise", "Firework rising", "Explosions") { layer(2.5, Pair(0.0, sweepNoise(1.5, nx(), 800.0, 3500.0, 1.2) { (it / 1.5) * 0.8 }), Pair(1.5, thud(75.0, nx()).g(1.3)), Pair(1.6, crackles(1.0, nx(), 50.0, 0.7, 120.0, 0.9))) }
    sc("boom_firecrackers", "Firecrackers", "Explosions") { crackles(3.0, nx(), 18.0, 0.7, 60.0, 1.6) }
    sc("boom_shockwave", "Shockwave", "Explosions") { layer(2.5, Pair(0.0, swoosh(2.0, nx(), 120.0, 40.0, 0.7, 3.0)), Pair(0.0, tone(2.0, { 40.0 }, { hit(it, 1.5) }))) }
    sc("boom_nuke", "Giant blast rumble", "Explosions") {
        val sd = nx()
        layer(8.0, Pair(0.0, noise(8.0, sd, { 0.012 }, { (1 - exp(-it * 3.0)) * exp(-it * 0.4) * 4.5 })), Pair(0.0, tone(8.0, { 30.0 }, { (1 - exp(-it * 3.0)) * exp(-it * 0.4) })), Pair(0.5, rocks(7.0, sd + 1, 20, 0.2, 1.0)))
    }

    // ---------------------------------------------------------------- RISERS AND DROPS (20)
    class Ri(val id: String, val label: String, val sec: Double, val f0: Double, val f1: Double, val tonal: Double, val hitEnd: Boolean)
    val risers = listOf(
        Ri("noise_short", "Short noise riser", 1.5, 300.0, 5000.0, 0.0, false),
        Ri("noise_med", "Noise riser", 3.0, 250.0, 6000.0, 0.0, false),
        Ri("noise_long", "Long noise riser", 5.0, 200.0, 7000.0, 0.0, false),
        Ri("tone_short", "Short tone riser", 1.5, 200.0, 1600.0, 1.0, false),
        Ri("tone_med", "Tone riser", 3.0, 150.0, 2200.0, 1.0, false),
        Ri("tone_long", "Long tone riser", 5.0, 100.0, 2600.0, 1.0, false),
        Ri("tense", "Tension riser", 4.0, 120.0, 900.0, 0.6, false),
        Ri("hit_short", "Riser into a hit", 2.0, 300.0, 4000.0, 0.4, true),
        Ri("hit_med", "Build-up and hit", 3.5, 200.0, 5000.0, 0.5, true),
        Ri("hit_long", "Long build-up and hit", 6.0, 150.0, 6000.0, 0.5, true),
        Ri("low", "Low rising rumble", 4.0, 40.0, 200.0, 0.8, false),
        Ri("fall_short", "Short fall", 1.5, 3000.0, 200.0, 0.4, false),
        Ri("fall_med", "Falling sound", 3.0, 3500.0, 150.0, 0.5, false),
        Ri("fall_long", "Long fall", 5.0, 4000.0, 100.0, 0.5, false),
        Ri("fall_hit", "Fall and thud", 3.0, 3000.0, 150.0, 0.4, true),
        Ri("power_down", "Power down", 2.5, 900.0, 40.0, 1.0, false),
        Ri("power_up", "Power up", 2.5, 60.0, 1200.0, 1.0, false),
        Ri("reverse", "Reverse swell", 2.5, 500.0, 2500.0, 0.0, false)
    )
    for (ri in risers) {
        val sd = nx()
        sc("rise_${ri.id}", ri.label, "Risers and drops") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            val rising = ri.f1 > ri.f0
            parts.add(Pair(0.0, sweepNoise(ri.sec, sd, ri.f0, ri.f1, 1.0) { val x = it / ri.sec; (if (rising) x * x else (1 - x)) * 1.8 }))
            if (ri.tonal > 0.0) parts.add(Pair(0.0, tone(ri.sec, { ri.f0 * Math.pow(ri.f1 / ri.f0, it / ri.sec) }, { val x = it / ri.sec; (if (rising) x else (1 - x)) * 0.5 * ri.tonal }, 0.4, 0.2)))
            if (ri.hitEnd) parts.add(Pair(ri.sec, thud(55.0, sd + 1).g(1.6)))
            layer(ri.sec + (if (ri.hitEnd) 0.7 else 0.1), *parts.toTypedArray())
        }
    }
    sc("rise_heartbeat", "Heartbeat riser", "Risers and drops") {
        val beat = layer(0.5, Pair(0.0, tone(0.25, { 60.0 }, { hit(it, 20.0) })), Pair(0.18, tone(0.25, { 50.0 }, { hit(it, 22.0) * 0.7 })))
        val parts = ArrayList<Pair<Double, FloatArray>>()
        var at = 0.0
        var gap = 1.0
        var c = 0
        while (at < 5.0) { parts.add(Pair(at, beat.g(0.4 + 0.1 * c))); at += gap; gap *= 0.88; c++ }
        layer(5.5, *parts.toTypedArray())
    }
    sc("rise_drum_roll", "Drum roll build", "Risers and drops") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        var at = 0.0
        var c = 0
        while (at < 3.5) { parts.add(Pair(at, resNoise(0.08, sd + c, 800.0, 1.5) { hit(it, 50.0) * (1.0 + 2.0 * at / 3.5) })); at += 0.11 - 0.07 * at / 3.5; c++ }
        layer(4.0, *parts.toTypedArray())
    }

    // ---------------------------------------------------------------- WHOOSHES (22)
    class Wh(val id: String, val label: String, val sec: Double, val f0: Double, val f1: Double, val q: Double, val lvl: Double)
    val whooshes = listOf(
        Wh("fast", "Fast swoosh", 0.25, 800.0, 4000.0, 1.0, 2.0),
        Wh("fast_low", "Fast low swoosh", 0.3, 200.0, 1200.0, 0.9, 2.0),
        Wh("med", "Swoosh", 0.5, 500.0, 3000.0, 1.0, 1.8),
        Wh("slow", "Slow swoosh", 1.0, 300.0, 2500.0, 0.9, 1.6),
        Wh("long", "Long whoosh", 1.6, 200.0, 3000.0, 0.8, 1.5),
        Wh("down", "Whoosh down", 0.6, 3500.0, 400.0, 1.0, 1.8),
        Wh("up", "Whoosh up", 0.6, 300.0, 3500.0, 1.0, 1.8),
        Wh("deep", "Deep whoosh", 0.9, 80.0, 500.0, 0.9, 2.2),
        Wh("air", "Air blast", 0.4, 1500.0, 2500.0, 0.6, 1.5),
        Wh("arrow", "Arrow flying past", 0.35, 2500.0, 800.0, 1.4, 1.8),
        Wh("sword", "Sword swing", 0.3, 600.0, 3500.0, 1.2, 2.0),
        Wh("whip", "Whip crack swish", 0.2, 1000.0, 5000.0, 1.5, 2.2),
        Wh("throw", "Thrown object", 0.45, 400.0, 1800.0, 1.0, 1.8),
        Wh("pass", "Something passing by", 0.9, 400.0, 900.0, 0.8, 1.8),
        Wh("fly", "Flyby", 1.2, 250.0, 1500.0, 0.8, 1.8),
        Wh("cloth", "Cape flick", 0.35, 500.0, 1500.0, 0.7, 1.6),
        Wh("wing", "Wing flap", 0.3, 300.0, 900.0, 0.8, 1.6),
        Wh("fist", "Fist swish", 0.18, 700.0, 2500.0, 1.2, 2.0),
        Wh("spin", "Spinning whoosh", 0.8, 500.0, 2200.0, 1.0, 1.6),
        Wh("hiss_pass", "High pass", 0.7, 1500.0, 5000.0, 1.2, 1.6)
    )
    for (w in whooshes) {
        val sd = nx()
        sc("wh_${w.id}", w.label, "Whooshes") { swoosh(w.sec, sd, w.f0, w.f1, w.q, w.lvl) }
    }
    sc("wh_double", "Double swoosh", "Whooshes") { val a = swoosh(0.3, nx(), 600.0, 3500.0, 1.1, 2.0); layer(0.7, Pair(0.0, a), Pair(0.28, a.g(0.8))) }
    sc("wh_triple", "Triple swoosh", "Whooshes") { val a = swoosh(0.25, nx(), 600.0, 3500.0, 1.1, 2.0); layer(0.9, Pair(0.0, a), Pair(0.22, a.g(0.9)), Pair(0.44, a.g(0.8))) }

    // ---------------------------------------------------------------- CAMERA AND TECH (32)
    sc("tech_shutter", "Camera shutter", "Camera and tech") { layer(0.4, Pair(0.0, tick(nx(), 2500.0)), Pair(0.07, tick(nx(), 1700.0)), Pair(0.0, thud(250.0, nx()).g(0.2))) }
    sc("tech_shutter_burst", "Camera burst", "Camera and tech") { val s = layer(0.3, Pair(0.0, tick(nx(), 2500.0)), Pair(0.06, tick(nx(), 1700.0))); pulses(8, 0.12, s) }
    sc("tech_flash_charge", "Flash charging", "Camera and tech") { tone(1.8, { 2000.0 * Math.pow(3.0, it / 1.8) }, { (it / 1.8) * 0.3 }) }
    sc("tech_flash", "Flash pop", "Camera and tech") { layer(0.5, Pair(0.0, noise(0.15, nx(), { 0.7 }, { hit(it, 30.0) * 1.5 }, true)), Pair(0.0, tone(0.4, { 6000.0 }, { hit(it, 12.0) * 0.2 }))) }
    sc("tech_projector", "Film projector", "Camera and tech") {
        val sd = nx()
        layer(4.0, Pair(0.0, pulses(96, 1.0 / 24.0, tick(sd, 1200.0).g(0.7))), Pair(0.0, tone(4.0, { 90.0 }, { 0.15 }, 0.7, 0.4)))
    }
    sc("tech_tape_rewind", "Tape rewinding", "Camera and tech") { layer(2.5, Pair(0.0, tone(2.5, { 800.0 + 600.0 * it }, { 0.3 + 0.1 * sin(it * 80.0) }, 0.5)), Pair(0.0, noise(2.5, nx(), { 0.5 }, { 0.2 }, true))) }
    sc("tech_static", "TV static", "Camera and tech") { noise(3.0, nx(), { 0.6 }, { 0.8 }, true) }
    sc("tech_radio_tune", "Radio tuning", "Camera and tech") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.4 }, { 0.3 }, true)), Pair(0.0, tone(4.0, { 600.0 + 1200.0 * (0.5 + 0.5 * sin(it * 2.5)) * (1 + sin(it * 7.0)) }, { 0.25 * (0.5 + 0.5 * sin(it * 3.0)) })))
    }
    sc("tech_keyboard", "Mechanical keyboard", "Camera and tech") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        var at = 0.05
        var c = 0
        while (at < 3.5) { parts.add(Pair(at, layer(0.08, Pair(0.0, tick(sd + c, 2400.0 + r.nextDouble() * 600.0)), Pair(0.03, tick(sd + 99 + c, 1500.0).g(0.7))))); at += 0.07 + r.nextDouble() * 0.15; c++ }
        layer(4.0, *parts.toTypedArray())
    }
    sc("tech_mouse", "Mouse click", "Camera and tech") { layer(0.3, Pair(0.0, tick(nx(), 2800.0)), Pair(0.06, tick(nx(), 2000.0).g(0.6))) }
    sc("tech_ping", "Notification ping", "Camera and tech") { bellTone(1400.0, 0.9, 6.0, doubleArrayOf(1.0, 2.0, 3.0)) }
    sc("tech_ping_two", "Two-tone ping", "Camera and tech") { layer(1.2, Pair(0.0, bellTone(1000.0, 0.7, 7.0, doubleArrayOf(1.0, 2.0))), Pair(0.18, bellTone(1500.0, 0.8, 7.0, doubleArrayOf(1.0, 2.0)))) }
    sc("tech_error", "Error buzz", "Camera and tech") { layer(0.8, Pair(0.0, beeps(180.0, 0.2, 0.08, 2).g(1.0))) }
    sc("tech_success", "Success chime", "Camera and tech") { arp(doubleArrayOf(523.0, 659.0, 784.0, 1047.0), 0.1, 0.8) }
    sc("tech_fail", "Failure tune", "Camera and tech") { arp(doubleArrayOf(392.0, 349.0, 311.0, 262.0), 0.2, 0.8) }
    sc("tech_loading", "Loading blips", "Camera and tech") {
        val r = java.util.Random(nx())
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 16) parts.add(Pair(c * 0.12, beep(800.0 + r.nextInt(8) * 150.0, 0.06)))
        layer(2.2, *parts.toTypedArray())
    }
    sc("tech_data", "Data stream", "Camera and tech") {
        val r = java.util.Random(nx())
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 40) parts.add(Pair(c * 0.05, beep(500.0 + r.nextInt(30) * 100.0, 0.03).g(0.6)))
        layer(2.2, *parts.toTypedArray())
    }
    sc("tech_hologram", "Hologram hum", "Camera and tech") { layer(3.0, Pair(0.0, tone(3.0, { 220.0 + 6.0 * sin(it * 4.0) }, { 0.4 }, 0.5, 0.3)), Pair(0.0, twinkles(3.0, nx(), 8, 2000.0, 4000.0).g(0.3))) }
    sc("tech_scanner", "Scanner sweep", "Camera and tech") { tone(1.6, { 400.0 + 1200.0 * bell(it / 1.6) }, { bell(it / 1.6) * 0.5 }, 0.3) }
    sc("tech_servo", "Robot servo", "Camera and tech") { layer(1.0, Pair(0.0, tone(0.9, { 300.0 + 500.0 * bell(it / 0.9) }, { bell(it / 0.9) * (0.5 + 0.2 * sin(it * 120.0)) }, 0.5)), Pair(0.0, noise(0.9, nx(), { 0.3 }, { bell(it / 0.9) * 0.2 }, true))) }
    sc("tech_printer", "Printer", "Camera and tech") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.3 }, { 0.4 * (0.5 + 0.5 * sin(it * 14.0)) }, true)), Pair(0.0, tone(4.0, { 160.0 }, { 0.15 }, 0.8)))
    }
    sc("tech_hdd", "Hard drive", "Camera and tech") {
        val sd = nx()
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 25) parts.add(Pair(r.nextDouble() * 3.0, tick(sd + c, 1400.0 + r.nextDouble() * 800.0)))
        layer(3.5, Pair(0.0, tone(3.5, { 110.0 }, { 0.12 }, 0.6)), *parts.toTypedArray())
    }
    sc("tech_fan", "Computer fan", "Camera and tech") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.2 }, { 0.5 }, true)), Pair(0.0, tone(4.0, { 120.0 }, { 0.15 }, 0.6))) }
    sc("tech_server", "Server room", "Camera and tech") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.15 }, { 0.8 })), Pair(0.0, tone(5.0, { 100.0 }, { 0.2 }, 0.7, 0.5)), Pair(0.0, noise(5.0, nx(), { 0.4 }, { 0.2 }, true))) }
    sc("el_hum", "Electric hum", "Electric") { tone(4.0, { 100.0 }, { 0.6 }, 0.6, 0.5) }
    sc("el_buzz", "Electric buzz", "Electric") { tone(4.0, { 120.0 }, { 0.6 }, 0.9, 0.8) }
    sc("el_spark", "Spark", "Electric") { layer(0.5, Pair(0.0, noise(0.12, nx(), { 0.7 }, { hit(it, 40.0) * 2.0 }, true)), Pair(0.0, crackles(0.4, nx(), 25.0, 0.7, 80.0, 1.0))) }
    sc("el_sparks", "Sparks showering", "Electric") { crackles(3.0, nx(), 35.0, 0.8, 100.0, 1.4) }
    sc("el_arc", "Electric arc", "Electric") { layer(3.0, Pair(0.0, noise(3.0, nx(), { 0.6 }, { 0.6 + 0.3 * sin(it * 90.0) }, true)), Pair(0.0, crackles(3.0, nx(), 60.0, 0.8, 90.0, 1.2)), Pair(0.0, tone(3.0, { 100.0 }, { 0.3 }, 0.8, 0.6))) }
    sc("el_surge", "Power surge", "Electric") { layer(2.5, Pair(0.0, tone(2.5, { 100.0 + 500.0 * (it / 2.5) * (it / 2.5) }, { (it / 2.5) * 0.6 }, 0.7, 0.5)), Pair(0.0, crackles(2.5, nx(), 30.0, 0.7, 80.0, 0.8))) }
    sc("el_short", "Short circuit", "Electric") { layer(2.0, Pair(0.0, noise(0.5, nx(), { 0.6 }, { hit(it, 6.0) * 2.0 }, true)), Pair(0.0, crackles(2.0, nx(), 40.0, 0.8, 70.0, 1.2)), Pair(0.4, tone(1.5, { 100.0 * exp(-it * 1.5) + 30.0 }, { exp(-it * 1.5) * 0.5 }, 0.6))) }
    sc("el_bulb", "Light bulb buzz", "Electric") { layer(3.0, Pair(0.0, tone(3.0, { 100.0 }, { 0.25 }, 0.9, 0.8)), Pair(0.0, crackles(3.0, nx(), 3.0, 0.7, 150.0, 0.4))) }
    sc("el_neon", "Neon flicker", "Electric") { layer(3.0, Pair(0.0, tone(3.0, { 100.0 }, { if ((it * 9.0).toInt() % 5 < 3) 0.35 else 0.05 }, 0.9, 0.8)), Pair(0.0, crackles(3.0, nx(), 8.0, 0.8, 120.0, 0.8))) }
    sc("el_transformer", "Transformer hum", "Electric") { layer(4.0, Pair(0.0, tone(4.0, { 50.0 }, { 0.6 }, 0.8, 0.7)), Pair(0.0, tone(4.0, { 150.0 }, { 0.2 }))) }
    sc("el_tesla", "Tesla coil", "Electric") { layer(3.5, Pair(0.0, crackles(3.5, nx(), 55.0, 0.8, 80.0, 1.3)), Pair(0.0, tone(3.5, { 120.0 }, { 0.3 }, 0.9, 0.8))) }
    sc("el_shock", "Static shock", "Electric") { layer(0.6, Pair(0.0, noise(0.08, nx(), { 0.8 }, { hit(it, 50.0) * 2.0 }, true)), Pair(0.0, tick(nx(), 4000.0))) }
    sc("el_fence", "Electric fence", "Electric") { pulses(4, 0.9, layer(0.2, Pair(0.0, tick(nx(), 3000.0)), Pair(0.0, noise(0.1, nx(), { 0.6 }, { hit(it, 30.0) }, true)))) }

    // ---------------------------------------------------------------- ENGINES AND MACHINES (28)
    sc("en_idle", "Engine idling", "Engines and machines") { engine(4.0, 38.0, 0.02, 0.4) }
    sc("en_idle_rough", "Rough engine idle", "Engines and machines") { engine(4.0, 32.0, 0.08, 0.5) }
    sc("en_rev", "Engine revving", "Engines and machines") { layer(3.0, Pair(0.0, tone(3.0, { 38.0 + 120.0 * bell(it / 3.0) }, { 0.5 + 0.3 * bell(it / 3.0) }, 0.8, 0.6)), Pair(0.0, noise(3.0, nx(), { 0.06 }, { 0.5 + bell(it / 3.0) }))) }
    sc("en_start", "Engine starting", "Engines and machines") { layer(3.0, Pair(0.0, tone(1.0, { 20.0 + 15.0 * it }, { 0.5 + 0.3 * sin(it * 25.0) }, 0.8)), Pair(0.8, engine(2.2, 36.0, 0.04, 0.4))) }
    sc("en_stall", "Engine stalling", "Engines and machines") { tone(2.5, { 38.0 * exp(-it * 0.8) + 8.0 }, { exp(-it * 0.9) * (0.6 + 0.3 * sin(it * 12.0)) }, 0.8, 0.6) }
    sc("en_truck", "Diesel truck idle", "Engines and machines") { engine(4.0, 24.0, 0.05, 0.7) }
    sc("en_motorbike", "Motorbike engine", "Engines and machines") { layer(3.0, Pair(0.0, tone(3.0, { 60.0 + 200.0 * bell(it / 3.0) }, { 0.5 }, 0.9, 0.7)), Pair(0.0, noise(3.0, nx(), { 0.15 }, { 0.5 }))) }
    sc("en_boat", "Boat motor", "Engines and machines") { layer(4.0, Pair(0.0, engine(4.0, 28.0, 0.06, 0.6)), Pair(0.0, noise(4.0, nx(), { 0.04 + 0.03 * bell((it % 2.0) / 2.0) }, { 1.2 }))) }
    sc("en_prop", "Propeller plane", "Engines and machines") { layer(4.0, Pair(0.0, tone(4.0, { 90.0 }, { 0.6 + 0.3 * sin(it * 90.0) }, 0.8, 0.6)), Pair(0.0, noise(4.0, nx(), { 0.1 }, { 0.5 }))) }
    sc("en_jet", "Jet engine", "Engines and machines") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.3 }, { (1 - exp(-it)) * 1.4 })), Pair(0.0, tone(5.0, { 200.0 + 300.0 * (1 - exp(-it)) }, { 0.2 }, 0.6))) }
    sc("en_heli", "Helicopter", "Engines and machines") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.05 }, { (0.6 + 0.4 * sin(it * 2.0 * PI * 9.0)) * 2.0 })), Pair(0.0, tone(4.0, { 70.0 }, { 0.3 }, 0.8))) }
    sc("en_train_rumble", "Train rumble", "Engines and machines") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.03 }, { 2.0 + 0.5 * sin(it * 20.0) })), Pair(0.0, pulses(10, 0.5, thud(70.0, nx()).g(0.4)))) }
    sc("en_steam_train", "Steam train chugging", "Engines and machines") { val ch = layer(0.5, Pair(0.0, noise(0.25, nx(), { 0.5 }, { hit(it, 14.0) * 1.5 }, true)), Pair(0.0, thud(70.0, nx()).g(0.4))); pulses(10, 0.35, ch) }
    sc("en_factory", "Factory", "Engines and machines") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.08 }, { 1.2 })), Pair(0.0, pulses(8, 0.6, thud(90.0, nx()).g(0.5))), Pair(0.0, tone(5.0, { 100.0 }, { 0.12 }, 0.7))) }
    sc("en_machine_hum", "Machine hum", "Engines and machines") { layer(4.0, Pair(0.0, tone(4.0, { 60.0 }, { 0.5 }, 0.8, 0.6)), Pair(0.0, noise(4.0, nx(), { 0.1 }, { 0.4 }))) }
    sc("en_conveyor", "Conveyor belt", "Engines and machines") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.1 }, { 0.6 })), Pair(0.0, pulses(16, 0.25, tick(nx(), 900.0).g(0.6)))) }
    sc("en_gears", "Gears turning", "Engines and machines") { layer(4.0, Pair(0.0, pulses(40, 0.1, tick(nx(), 1300.0).g(0.7))), Pair(0.0, noise(4.0, nx(), { 0.06 }, { 0.5 }))) }
    sc("en_clockwork", "Clockwork", "Engines and machines") { layer(4.0, Pair(0.0, pulses(20, 0.2, tick(nx(), 2400.0))), Pair(0.0, tone(4.0, { 440.0 }, { 0.03 }))) }
    sc("en_piston", "Pistons", "Engines and machines") { val p = layer(0.6, Pair(0.0, thud(80.0, nx()).g(0.7)), Pair(0.25, noise(0.3, nx(), { 0.5 }, { hit(it, 8.0) }, true))); pulses(6, 0.7, p) }
    sc("en_press", "Hydraulic press", "Engines and machines") { layer(3.0, Pair(0.0, tone(1.5, { 100.0 + 40.0 * it }, { bell(it / 1.5) * 0.5 }, 0.7)), Pair(1.5, thud(60.0, nx()).g(1.2)), Pair(1.5, noise(1.0, nx(), { 0.5 }, { hit(it, 5.0) }, true))) }
    sc("en_drill", "Power drill", "Engines and machines") { layer(2.5, Pair(0.0, tone(2.5, { 300.0 + 60.0 * bell(it / 2.5) }, { 0.5 }, 0.9, 0.8)), Pair(0.0, noise(2.5, nx(), { 0.3 }, { 0.5 }, true))) }
    sc("en_grinder", "Angle grinder", "Engines and machines") { layer(3.0, Pair(0.0, noise(3.0, nx(), { 0.5 }, { 0.8 }, true)), Pair(0.0, tone(3.0, { 600.0 }, { 0.2 }, 0.9, 0.8)), Pair(0.0, crackles(3.0, nx(), 40.0, 0.8, 80.0, 0.8))) }
    sc("en_chainsaw", "Chainsaw", "Engines and machines") { layer(3.5, Pair(0.0, tone(3.5, { 120.0 + 40.0 * bell(it / 3.5) }, { 0.6 }, 0.9, 0.8)), Pair(0.0, noise(3.5, nx(), { 0.25 }, { 0.7 }, true))) }
    sc("en_mower", "Lawn mower", "Engines and machines") { layer(4.0, Pair(0.0, engine(4.0, 50.0, 0.03, 0.6)), Pair(0.0, noise(4.0, nx(), { 0.3 }, { 0.3 }, true))) }
    sc("en_generator", "Generator", "Engines and machines") { engine(4.0, 45.0, 0.015, 0.5) }
    sc("en_washing", "Washing machine", "Engines and machines") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.06 }, { 0.8 + 0.4 * sin(it * 4.0) })), Pair(0.0, tone(5.0, { 60.0 + 20.0 * sin(it * 1.5) }, { 0.3 }, 0.6))) }
    sc("en_fridge", "Fridge hum", "Engines and machines") { layer(4.0, Pair(0.0, tone(4.0, { 55.0 }, { 0.5 }, 0.8, 0.5)), Pair(0.0, noise(4.0, nx(), { 0.04 }, { 0.3 }))) }
    sc("en_aircon", "Air conditioner", "Engines and machines") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.15 }, { 0.8 })), Pair(0.0, tone(4.0, { 120.0 }, { 0.12 }, 0.6))) }

    // ---------------------------------------------------------------- SIRENS AND ALARMS (18)
    sc("al_police", "Police siren", "Sirens and alarms") { tone(4.0, { if ((it * 1.6).toInt() % 2 == 0) 720.0 else 960.0 }, { 0.5 }, 0.4, 0.3) }
    sc("al_wail", "Wailing siren", "Sirens and alarms") { tone(5.0, { 600.0 + 600.0 * bell((it % 2.5) / 2.5) }, { 0.5 }, 0.4, 0.3) }
    sc("al_yelp", "Yelping siren", "Sirens and alarms") { tone(3.0, { 600.0 + 700.0 * bell((it % 0.35) / 0.35) }, { 0.5 }, 0.4, 0.3) }
    sc("al_ambulance", "Ambulance", "Sirens and alarms") { tone(4.0, { if ((it * 2.0).toInt() % 2 == 0) 650.0 else 870.0 }, { 0.5 }, 0.5, 0.3) }
    sc("al_fire_engine", "Fire engine siren", "Sirens and alarms") { tone(5.0, { 500.0 + 500.0 * bell((it % 3.0) / 3.0) }, { 0.5 }, 0.6, 0.4) }
    sc("al_air_raid", "Air raid siren", "Sirens and alarms") { tone(8.0, { 300.0 + 350.0 * bell((it % 6.0) / 6.0) }, { 0.6 }, 0.5, 0.4) }
    sc("al_car", "Car alarm", "Sirens and alarms") { tone(4.0, { 900.0 + 500.0 * ((it * 4.0) % 1.0) }, { 0.5 }, 0.6, 0.4) }
    sc("al_burglar", "Burglar alarm", "Sirens and alarms") { beeps(1800.0, 0.25, 0.25, 8) }
    sc("al_smoke", "Smoke alarm", "Sirens and alarms") { val b = beeps(3100.0, 0.18, 0.1, 3); pulses(2, 1.6, b) }
    sc("al_bell", "Fire alarm bell", "Sirens and alarms") { val b = bellTone(1100.0, 0.15, 25.0, doubleArrayOf(1.0, 2.4, 3.9)); pulses(30, 0.05, b, 1.0) }
    sc("al_clock", "Alarm clock", "Sirens and alarms") { val b = beeps(2200.0, 0.08, 0.06, 4); pulses(3, 0.8, b) }
    sc("al_alert", "Emergency alert tone", "Sirens and alarms") { layer(3.0, Pair(0.0, tone(3.0, { 853.0 }, { 0.3 })), Pair(0.0, tone(3.0, { 960.0 }, { 0.3 }))) }
    sc("al_klaxon", "Klaxon", "Sirens and alarms") { tone(4.0, { 200.0 }, { if (it % 1.0 < 0.6) 0.7 else 0.0 }, 0.9, 0.8) }
    sc("al_buzzer", "Buzzer", "Sirens and alarms") { tone(1.2, { 150.0 }, { 0.7 }, 0.9, 0.8) }
    sc("al_ship_horn", "Ship horn", "Sirens and alarms") { layer(3.5, Pair(0.0, tone(3.0, { 110.0 }, { (1 - exp(-it * 10.0)) * (if (it < 2.5) 1.0 else 3.0 - it * 1.2).coerceAtLeast(0.0) * 0.6 }, 0.8, 0.6)), Pair(0.0, tone(3.0, { 138.0 }, { (1 - exp(-it * 10.0)) * 0.4 }, 0.6))) }
    sc("al_train_horn", "Train horn", "Sirens and alarms") { layer(3.5, Pair(0.0, tone(3.0, { 311.0 }, { (1 - exp(-it * 15.0)) * 0.6 }, 0.6, 0.4)), Pair(0.0, tone(3.0, { 392.0 }, { (1 - exp(-it * 15.0)) * 0.5 }, 0.6, 0.4))) }
    sc("al_car_horn", "Car horn", "Sirens and alarms") { layer(1.0, Pair(0.0, tone(0.8, { 400.0 }, { 0.6 }, 0.6, 0.4)), Pair(0.0, tone(0.8, { 500.0 }, { 0.5 }, 0.6, 0.4))) }
    sc("al_truck_horn", "Truck horn", "Sirens and alarms") { layer(2.0, Pair(0.0, tone(1.8, { 220.0 }, { 0.6 }, 0.8, 0.6)), Pair(0.0, tone(1.8, { 277.0 }, { 0.5 }, 0.8, 0.6))) }

    // ---------------------------------------------------------------- VEHICLES (22)
    fun pass(sec: Double, f0: Double, f1: Double, rough: Double): FloatArray = layer(
        sec,
        Pair(0.0, tone(sec, { f0 + (f1 - f0) * (it / sec) }, { bell(it / sec) * 0.6 }, 0.8, 0.6)),
        Pair(0.0, noise(sec, f0.toLong() + 11, { 0.07 }, { bell(it / sec) * rough }))
    )
    sc("veh_car_pass", "Car passing", "Vehicles") { pass(3.0, 110.0, 70.0, 1.2) }
    sc("veh_car_fast", "Fast car passing", "Vehicles") { pass(2.0, 220.0, 110.0, 1.6) }
    sc("veh_truck_pass", "Truck passing", "Vehicles") { pass(4.0, 70.0, 50.0, 2.0) }
    sc("veh_bike_pass", "Motorbike passing", "Vehicles") { pass(2.5, 260.0, 130.0, 1.0) }
    sc("veh_bus", "Bus pulling away", "Vehicles") { layer(5.0, Pair(0.0, engine(5.0, 28.0, 0.05, 0.8)), Pair(3.0, noise(1.2, nx(), { 0.6 }, { hit(it, 3.0) * 0.6 }, true))) }
    sc("veh_door", "Car door closing", "Vehicles") { layer(0.8, Pair(0.0, thud(130.0, nx())), Pair(0.02, tick(nx(), 1800.0)), Pair(0.12, tick(nx(), 2200.0).g(0.6))) }
    sc("veh_brake", "Brakes screeching", "Vehicles") { tone(1.8, { 1700.0 - 500.0 * it / 1.8 }, { bell(it / 1.8) * 0.4 }, 0.6, 0.5) }
    sc("veh_skid", "Tyres skidding", "Vehicles") { layer(2.0, Pair(0.0, noise(2.0, nx(), { 0.5 }, { bell(it / 2.0) * 0.7 }, true)), Pair(0.0, tone(2.0, { 800.0 - 200.0 * it / 2.0 }, { bell(it / 2.0) * 0.3 }, 0.8, 0.6))) }
    sc("veh_crash", "Car crash", "Vehicles") { val sd = nx(); layer(3.0, Pair(0.0, noise(0.8, sd, { 0.3 }, { hit(it, 5.0) * 2.5 })), Pair(0.0, thud(60.0, sd + 1).g(1.4)), Pair(0.05, rocks(2.0, sd + 2, 14, 0.5, 0.9)), Pair(0.1, bellTone(900.0, 1.5, 4.0).g(0.3))) }
    sc("veh_horn_pass", "Horn passing by", "Vehicles") { layer(3.5, Pair(0.0, tone(2.5, { 420.0 - 60.0 * it / 2.5 }, { bell(it / 2.5) * 0.5 }, 0.6, 0.4)), Pair(0.0, pass(3.5, 100.0, 60.0, 1.0))) }
    sc("veh_bike_bell", "Bicycle bell", "Vehicles") { pulses(2, 0.2, bellTone(2600.0, 0.5, 8.0, doubleArrayOf(1.0, 2.4, 4.0))) }
    sc("veh_bike_chain", "Bicycle chain", "Vehicles") { layer(3.0, Pair(0.0, pulses(30, 0.1, tick(nx(), 2000.0).g(0.5))), Pair(0.0, noise(3.0, nx(), { 0.15 }, { 0.2 }))) }
    sc("veh_train_pass", "Train passing", "Vehicles") { layer(6.0, Pair(0.0, noise(6.0, nx(), { 0.05 }, { bell(it / 6.0) * 3.0 })), Pair(0.0, pulses(24, 0.25, thud(80.0, nx()).g(0.4))), Pair(0.0, tone(6.0, { 100.0 - 30.0 * it / 6.0 }, { bell(it / 6.0) * 0.3 }, 0.6))) }
    sc("veh_subway", "Subway arriving", "Vehicles") { layer(6.0, Pair(0.0, noise(6.0, nx(), { 0.04 + 0.04 * bell(it / 6.0) }, { bell(it / 6.0) * 3.0 })), Pair(0.0, tone(6.0, { 200.0 + 500.0 * bell(it / 6.0) }, { bell(it / 6.0) * 0.15 }, 0.5)), Pair(5.0, noise(1.0, nx(), { 0.5 }, { hit(it, 3.0) * 0.6 }, true))) }
    sc("veh_tram", "Tram bell", "Vehicles") { pulses(4, 0.18, bellTone(1200.0, 0.4, 10.0, doubleArrayOf(1.0, 2.5, 4.1))) }
    sc("veh_plane_fly", "Plane flying over", "Vehicles") { layer(7.0, Pair(0.0, noise(7.0, nx(), { 0.08 }, { bell(it / 7.0) * 2.5 })), Pair(0.0, tone(7.0, { 160.0 - 40.0 * it / 7.0 }, { bell(it / 7.0) * 0.3 }, 0.6))) }
    sc("veh_jet_takeoff", "Jet taking off", "Vehicles") { layer(7.0, Pair(0.0, noise(7.0, nx(), { 0.05 + 0.3 * (it / 7.0) }, { (it / 7.0) * (1 - 0.5 * it / 7.0) * 4.0 })), Pair(0.0, tone(7.0, { 100.0 + 500.0 * it / 7.0 }, { 0.2 * (it / 7.0) }, 0.6))) }
    sc("veh_heli_pass", "Helicopter passing", "Vehicles") { layer(6.0, Pair(0.0, noise(6.0, nx(), { 0.05 }, { bell(it / 6.0) * (0.6 + 0.4 * sin(it * 2.0 * PI * 9.0)) * 3.0 })), Pair(0.0, tone(6.0, { 70.0 }, { bell(it / 6.0) * 0.3 }, 0.8))) }
    sc("veh_ship", "Ship on the sea", "Vehicles") { layer(6.0, Pair(0.0, engine(6.0, 22.0, 0.02, 0.8)), Pair(0.0, noise(6.0, nx(), { 0.03 + 0.03 * bell((it % 4.0) / 4.0) }, { 1.5 }))) }
    sc("veh_oars", "Rowing boat", "Vehicles") { val sd = nx(); val p = layer(1.4, Pair(0.0, noise(0.5, sd, { 0.4 }, { bell(it / 0.5) * 0.9 })), Pair(0.5, dripping(sd + 1, 0.8, 0.1, 500.0, 900.0, false)), Pair(1.0, tick(sd + 2, 600.0).g(0.4))); pulses(3, 1.4, p) }
    sc("veh_cart", "Horse and cart", "Vehicles") { val sd = nx(); layer(5.0, Pair(0.0, pulses(14, 0.35, thud(140.0, sd).g(0.5))), Pair(0.0, noise(5.0, sd + 1, { 0.1 }, { 0.5 })), Pair(0.0, tone(5.0, { 300.0 + 20.0 * sin(it * 9.0) }, { 0.04 }, 0.8))) }
    sc("veh_skate", "Skateboard", "Vehicles") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.1 }, { 0.9 + 0.3 * sin(it * 3.0) })), Pair(1.5, tick(nx(), 1500.0).g(1.5)), Pair(1.51, thud(150.0, nx()).g(0.5))) }

    // ---------------------------------------------------------------- CROWDS AND ROOMS (18)
    class Cr(val id: String, val label: String, val sec: Double, val voices: Int, val lo: Double, val hi: Double, val syl: Double, val bright: Double, val swell: Boolean, val shout: Boolean)
    val crowds = listOf(
        Cr("small", "Small group talking", 5.0, 4, 100.0, 220.0, 0.22, 1.0, false, false),
        Cr("medium", "Crowd murmur", 5.0, 14, 90.0, 240.0, 0.2, 1.0, false, false),
        Cr("large", "Large crowd", 5.0, 30, 90.0, 260.0, 0.18, 1.0, false, false),
        Cr("whisper", "Whispering crowd", 5.0, 10, 150.0, 300.0, 0.25, 1.4, false, false),
        Cr("cheer", "Crowd cheering", 4.0, 26, 120.0, 300.0, 0.4, 1.1, true, true),
        Cr("cheer_small", "Small cheer", 3.0, 8, 120.0, 300.0, 0.4, 1.1, true, true),
        Cr("boo", "Crowd booing", 4.0, 20, 90.0, 150.0, 0.6, 0.8, true, true),
        Cr("gasp", "Crowd reacting", 3.0, 18, 120.0, 280.0, 0.3, 1.2, true, false),
        Cr("stadium", "Stadium roar", 6.0, 40, 90.0, 280.0, 0.35, 1.0, true, true),
        Cr("market", "Busy market", 6.0, 16, 100.0, 260.0, 0.2, 1.1, false, true),
        Cr("party", "Party", 5.0, 18, 100.0, 280.0, 0.22, 1.1, false, true),
        Cr("school", "School corridor", 5.0, 22, 220.0, 380.0, 0.2, 1.3, false, true),
        Cr("kids", "Kids playing", 5.0, 12, 260.0, 420.0, 0.25, 1.4, false, true),
        Cr("chant", "Crowd chanting (approx)", 5.0, 24, 100.0, 200.0, 0.5, 0.9, false, true)
    )
    for (c in crowds) {
        val sd = nx()
        sc("crowd_${c.id}", c.label, "Crowds") { babble(sd, c.sec, c.voices, c.lo, c.hi, c.syl, c.bright, c.swell, c.shout) }
    }
    sc("crowd_applause", "Applause", "Crowds") { layer(5.0, Pair(0.0, crackles(5.0, nx(), 220.0, 0.6, 120.0, 0.9)), Pair(0.0, noise(5.0, nx(), { 0.5 }, { 0.4 * bell(it / 5.0) }, true))) }
    sc("crowd_applause_small", "Small applause", "Crowds") { layer(3.0, Pair(0.0, crackles(3.0, nx(), 60.0, 0.6, 120.0, 0.9))) }
    sc("crowd_slow_clap", "Slow clapping", "Crowds") { val c = layer(0.3, Pair(0.0, noise(0.1, nx(), { 0.5 }, { hit(it, 40.0) * 1.5 }, true)), Pair(0.0, thud(250.0, nx()).g(0.3))); pulses(6, 0.7, c) }
    sc("room_restaurant", "Restaurant", "Crowds") { layer(6.0, Pair(0.0, babble(nx(), 6.0, 10, 100.0, 260.0, 0.22, 1.0, false, false)), Pair(0.0, twinkles(6.0, nx(), 8, 2000.0, 3500.0).g(0.4))) }
    sc("room_cafe", "Cafe", "Crowds") { layer(6.0, Pair(0.0, babble(nx(), 6.0, 6, 100.0, 260.0, 0.22, 1.0, false, false)), Pair(0.0, twinkles(6.0, nx(), 5, 1800.0, 3000.0).g(0.4))) }
    sc("room_office", "Office", "Crowds") { layer(6.0, Pair(0.0, babble(nx(), 6.0, 3, 100.0, 260.0, 0.25, 1.0, false, false).g(0.5)), Pair(0.0, noise(6.0, nx(), { 0.15 }, { 0.4 })), Pair(0.0, pulses(14, 0.4, tick(nx(), 2400.0).g(0.3)))) }
    sc("room_library", "Library", "Crowds") { layer(6.0, Pair(0.0, noise(6.0, nx(), { 0.01 }, { 1.2 })), Pair(2.0, tick(nx(), 900.0).g(0.3)), Pair(4.0, tick(nx(), 800.0).g(0.2))) }
    sc("room_church", "Big echoing hall", "Crowds") { echoes(layer(1.0, Pair(0.0, thud(120.0, nx()).g(0.5)), Pair(0.3, tick(nx(), 1200.0).g(0.6))), 2.0, Pair(0.3, 0.5), Pair(0.7, 0.35), Pair(1.2, 0.2), Pair(1.8, 0.1)) }

    // ---------------------------------------------------------------- HORROR (26)
    sc("hr_drone_low", "Low horror drone", "Horror") { drone(6.0, 55.0, 0.01, 0.4) }
    sc("hr_drone_mid", "Creepy drone", "Horror") { drone(6.0, 110.0, 0.012, 0.5) }
    sc("hr_drone_high", "High eerie tone", "Horror") { drone(6.0, 880.0, 0.006, 0.1).g(0.5) }
    sc("hr_dissonance", "Dissonant cluster", "Horror") { layer(5.0, Pair(0.0, tone(5.0, { 220.0 }, { bell(it / 5.0) * 0.4 }, 0.3)), Pair(0.0, tone(5.0, { 233.0 }, { bell(it / 5.0) * 0.4 }, 0.3)), Pair(0.0, tone(5.0, { 247.0 }, { bell(it / 5.0) * 0.3 }, 0.3)), Pair(0.0, tone(5.0, { 311.0 }, { bell(it / 5.0) * 0.3 }, 0.3))) }
    sc("hr_heartbeat", "Heartbeat", "Horror") { val b = layer(1.0, Pair(0.0, tone(0.25, { 60.0 }, { hit(it, 20.0) })), Pair(0.2, tone(0.25, { 50.0 }, { hit(it, 22.0) * 0.7 }))); pulses(5, 1.0, b) }
    sc("hr_heartbeat_fast", "Fast heartbeat", "Horror") { val b = layer(0.6, Pair(0.0, tone(0.2, { 65.0 }, { hit(it, 25.0) })), Pair(0.14, tone(0.2, { 55.0 }, { hit(it, 27.0) * 0.7 }))); pulses(10, 0.5, b) }
    sc("hr_whisper", "Whispers (approx)", "Horror") { val sd = nx(); layer(5.0, Pair(0.0, resNoise(5.0, sd, 2500.0, 1.2) { 0.8 * (0.5 + 0.5 * sin(it * 13.0)) * bell((it % 2.5) / 2.5) }), Pair(0.0, resNoise(5.0, sd + 1, 1400.0, 2.0) { 0.6 * (0.5 + 0.5 * sin(it * 9.0)) * bell((it % 2.0) / 2.0) })) }
    sc("hr_ghost", "Ghostly wail", "Horror") { tone(4.0, { 500.0 + 250.0 * sin(it * 1.4) + 15.0 * sin(it * 8.0) }, { bell(it / 4.0) * 0.6 }, 0.4, 0.2) }
    sc("hr_ghost_low", "Deep ghost moan", "Horror") { tone(4.5, { 190.0 + 80.0 * sin(it * 1.0) + 8.0 * sin(it * 6.0) }, { bell(it / 4.5) * 0.7 }, 0.5, 0.3) }
    sc("hr_musicbox", "Creepy music box", "Horror") { arp(doubleArrayOf(659.0, 622.0, 659.0, 622.0, 659.0, 494.0, 587.0, 523.0, 440.0), 0.35, 1.0) }
    sc("hr_screech", "String screech", "Horror") { layer(2.5, Pair(0.0, tone(2.5, { 1500.0 + 800.0 * it / 2.5 }, { bell(it / 2.5) * 0.4 }, 0.6, 0.4)), Pair(0.0, tone(2.5, { 1560.0 + 840.0 * it / 2.5 }, { bell(it / 2.5) * 0.4 }, 0.6, 0.4))) }
    sc("hr_stinger", "Horror stinger", "Horror") { layer(2.5, Pair(0.0, thud(55.0, nx()).g(1.3)), Pair(0.0, tone(2.0, { 1400.0 }, { hit(it, 2.5) * 0.4 }, 0.5, 0.4)), Pair(0.0, tone(2.0, { 1480.0 }, { hit(it, 2.5) * 0.4 }, 0.5, 0.4))) }
    sc("hr_jump", "Jump scare hit", "Horror") { layer(1.5, Pair(0.0, noise(0.4, nx(), { 0.5 }, { hit(it, 6.0) * 2.5 }, true)), Pair(0.0, thud(50.0, nx()).g(1.5)), Pair(0.0, tone(1.2, { 1200.0 }, { hit(it, 4.0) * 0.5 }, 0.5, 0.4))) }
    sc("hr_breath", "Heavy breathing", "Horror") { val sd = nx(); noise(5.0, sd, { 0.2 }, { bell((it % 2.5) / 2.5) * 1.4 }) }
    sc("hr_scratch", "Scratching", "Horror") { val sd = nx(); layer(3.0, Pair(0.0, noise(3.0, sd, { 0.5 }, { (if ((it * 5.0) % 1.0 < 0.5) 1.0 else 0.0) * 0.6 }, true))) }
    sc("hr_knock_inside", "Knocking from inside", "Horror") { val k = resNoise(0.25, nx(), 380.0, 6.0) { hit(it, 22.0) * 3.0 }; layer(4.0, Pair(0.0, k), Pair(0.6, k), Pair(1.2, k), Pair(3.0, k.g(1.2))) }
    sc("hr_chains", "Dragging chains", "Horror") { chainsSound(nx(), 4.0, 8, 1.0, true) }
    sc("hr_chain_rattle", "Chains rattling", "Horror") { chainsSound(nx(), 3.0, 10, 1.2, false) }
    sc("hr_creak", "Creepy floor creak", "Horror") { tone(2.5, { 150.0 + 60.0 * sin(it * 2.0) + 15.0 * sin(it * 25.0) }, { bell(it / 2.5) * 0.5 }, 0.7, 0.5) }
    sc("hr_choir", "Ghostly choir (approx)", "Horror") { layer(6.0, Pair(0.0, tone(6.0, { 262.0 }, { bell(it / 6.0) * 0.3 }, 0.5, 0.3)), Pair(0.0, tone(6.0, { 311.0 }, { bell(it / 6.0) * 0.3 }, 0.5, 0.3)), Pair(0.0, tone(6.0, { 392.0 }, { bell(it / 6.0) * 0.3 }, 0.5, 0.3)), Pair(0.0, tone(6.0, { 466.0 }, { bell(it / 6.0) * 0.25 }, 0.5, 0.3))) }
    sc("hr_growl", "Deep growl (approx)", "Horror") { layer(3.0, Pair(0.0, tone(3.0, { 70.0 + 10.0 * sin(it * 20.0) }, { bell(it / 3.0) * 0.8 }, 0.9, 0.8)), Pair(0.0, noise(3.0, nx(), { 0.06 }, { bell(it / 3.0) * 1.5 }))) }
    sc("hr_clock", "Ominous clock chime", "Horror") { pulses(4, 1.6, bellTone(110.0, 2.2, 1.4, doubleArrayOf(1.0, 2.0, 2.76, 5.4))) }
    sc("hr_ticktock", "Tick tock", "Horror") { pulses(10, 0.5, tick(nx(), 1500.0)) }
    sc("hr_static_whisper", "Radio static", "Horror") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.5 }, { 0.5 }, true)), Pair(0.0, resNoise(4.0, nx(), 1200.0, 3.0) { 0.5 * (0.5 + 0.5 * sin(it * 3.0)) })) }
    sc("hr_dark_steps", "Footsteps in the dark", "Horror") { echoes(walk(6, 0.8, 0, nx()).g(0.7), 1.2, Pair(0.2, 0.4), Pair(0.5, 0.25), Pair(0.9, 0.12)) }
    sc("hr_pulse", "Tension pulse", "Horror") { layer(5.0, Pair(0.0, tone(5.0, { 50.0 }, { (0.5 + 0.5 * sin(it * 2.0 * PI * 1.2)) * 0.8 }, 0.5))) }

    // ---------------------------------------------------------------- ANCIENT AND BATTLE (28)
    sc("bt_sword_draw", "Sword drawn", "Ancient and battle") { layer(1.4, Pair(0.0, swoosh(0.6, nx(), 3000.0, 6000.0, 2.0, 2.0)), Pair(0.3, bellTone(2400.0, 1.0, 5.0, doubleArrayOf(1.0, 2.7, 5.0)).g(0.4))) }
    sc("bt_sword_clash", "Sword clash", "Ancient and battle") { layer(1.5, Pair(0.0, noise(0.1, nx(), { 0.7 }, { hit(it, 40.0) * 2.0 }, true)), Pair(0.0, bellTone(1300.0, 1.4, 5.0, doubleArrayOf(1.0, 2.3, 3.7, 5.1)))) }
    sc("bt_sword_fight", "Sword fight", "Ancient and battle") { val sd = nx(); val r = java.util.Random(sd); val parts = ArrayList<Pair<Double, FloatArray>>(); for (c in 0 until 7) parts.add(Pair(c * 0.5 + r.nextDouble() * 0.2, bellTone(900.0 + r.nextDouble() * 900.0, 0.7, 7.0, doubleArrayOf(1.0, 2.3, 3.7)).g(0.5 + r.nextDouble() * 0.5))); layer(4.0, *parts.toTypedArray()) }
    sc("bt_sword_slash", "Sword slash", "Ancient and battle") { layer(0.7, Pair(0.0, swoosh(0.3, nx(), 800.0, 4000.0, 1.3, 2.0)), Pair(0.25, thud(180.0, nx()).g(0.4))) }
    sc("bt_shield", "Shield hit", "Ancient and battle") { layer(1.0, Pair(0.0, thud(110.0, nx()).g(1.2)), Pair(0.0, resNoise(0.3, nx(), 420.0, 7.0) { hit(it, 18.0) * 2.0 })) }
    sc("bt_arrow_shot", "Arrow shot", "Ancient and battle") { layer(1.2, Pair(0.0, tone(0.3, { 160.0 }, { hit(it, 18.0) * 0.8 }, 0.5)), Pair(0.05, swoosh(0.5, nx(), 3000.0, 1000.0, 1.4, 1.6))) }
    sc("bt_arrow_hit", "Arrow hitting", "Ancient and battle") { layer(0.8, Pair(0.0, thud(230.0, nx()).g(0.7)), Pair(0.02, tone(0.5, { 330.0 + 20.0 * sin(it * 60.0) }, { hit(it, 7.0) * 0.4 }))) }
    sc("bt_volley", "Arrow volley", "Ancient and battle") { val sd = nx(); val r = java.util.Random(sd); val parts = ArrayList<Pair<Double, FloatArray>>(); for (c in 0 until 20) parts.add(Pair(r.nextDouble() * 1.6, swoosh(0.5, sd + c, 3000.0, 1000.0, 1.4, 1.2))); layer(3.0, *parts.toTypedArray(), Pair(1.3, rocks(1.5, sd + 99, 14, 0.5, 0.5))) }
    sc("bt_bow", "Bowstring", "Ancient and battle") { tone(0.8, { 150.0 }, { hit(it, 9.0) * 0.8 }, 0.5, 0.3) }
    sc("bt_catapult", "Catapult", "Ancient and battle") { layer(4.0, Pair(0.0, tone(1.5, { 100.0 + 80.0 * it }, { bell(it / 1.5) * 0.4 }, 0.8)), Pair(1.5, thud(70.0, nx()).g(1.3)), Pair(1.6, swoosh(1.5, nx(), 300.0, 1000.0, 0.8, 1.6)), Pair(3.2, thud(55.0, nx()).g(1.3))) }
    sc("bt_cannon", "Old cannon", "Ancient and battle") { layer(3.0, Pair(0.0, noise(1.5, nx(), { 0.15 }, { hit(it, 3.0) * 3.0 })), Pair(0.0, thud(50.0, nx()).g(1.5)), Pair(0.0, noise(0.2, nx(), { 0.7 }, { hit(it, 25.0) * 2.0 }, true))) }
    sc("bt_drums_war", "War drums", "Ancient and battle") { val d = drumHit(70.0, 7.0, 1.0); layer(5.0, Pair(0.0, d), Pair(0.8, d.g(0.8)), Pair(1.6, d), Pair(2.1, d.g(0.7)), Pair(2.6, d), Pair(3.4, d.g(0.8)), Pair(4.0, d)) }
    sc("bt_drums_tribal", "Tribal drums", "Ancient and battle") { val d = drumHit(110.0, 9.0, 1.2); val e = drumHit(150.0, 10.0, 1.2); layer(5.0, Pair(0.0, d), Pair(0.4, e), Pair(0.6, e.g(0.8)), Pair(1.2, d), Pair(1.6, e), Pair(2.0, d), Pair(2.4, e.g(0.8)), Pair(2.6, e.g(0.8)), Pair(3.2, d), Pair(3.6, e)) }
    sc("bt_drums_slow", "Slow heavy drums", "Ancient and battle") { pulses(4, 1.2, drumHit(55.0, 4.0, 0.8)) }
    sc("bt_horn_war", "War horn", "Ancient and battle") { layer(4.5, Pair(0.0, tone(4.0, { 120.0 + 10.0 * (1 - exp(-it * 3.0)) }, { (1 - exp(-it * 4.0)) * (if (it < 3.0) 1.0 else 4.0 - it) * 0.7 }, 0.8, 0.7)), Pair(0.0, noise(4.0, nx(), { 0.05 }, { 0.2 }))) }
    sc("bt_horn_call", "Horn call", "Ancient and battle") { val h = tone(0.8, { 196.0 }, { bell(it / 0.8) * 0.7 }, 0.8, 0.6); layer(3.0, Pair(0.0, h), Pair(0.9, h.g(0.9)), Pair(1.8, tone(1.0, { 262.0 }, { bell(it / 1.0) * 0.7 }, 0.8, 0.6))) }
    sc("bt_fanfare", "Trumpet fanfare (approx)", "Ancient and battle") { layer(4.0, Pair(0.0, tone(0.3, { 392.0 }, { bell(it / 0.3) * 0.7 }, 0.7, 0.5)), Pair(0.35, tone(0.3, { 392.0 }, { bell(it / 0.3) * 0.7 }, 0.7, 0.5)), Pair(0.7, tone(0.3, { 523.0 }, { bell(it / 0.3) * 0.7 }, 0.7, 0.5)), Pair(1.1, tone(1.4, { 659.0 }, { bell(it / 1.4) * 0.8 }, 0.7, 0.5))) }
    sc("bt_armor", "Armour clanking", "Ancient and battle") { chainsSound(nx(), 3.0, 4, 0.5, false) }
    sc("bt_mail", "Chain mail jingle", "Ancient and battle") { chainsSound(nx(), 3.0, 14, 1.4, false).g(0.7) }
    sc("bt_march", "Army marching", "Ancient and battle") { val sd = nx(); layer(5.0, Pair(0.0, walk(8, 0.55, 0, sd)), Pair(0.01, walk(8, 0.55, 0, sd + 3).g(0.8)), Pair(0.02, walk(8, 0.55, 0, sd + 6).g(0.8)), Pair(0.0, chainsSound(sd + 9, 5.0, 3, 0.7, false).g(0.5))) }
    sc("bt_charge", "Cavalry charge", "Ancient and battle") { val sd = nx(); val parts = ArrayList<Pair<Double, FloatArray>>(); for (h in 0 until 4) for (c in 0 until 8) { val b = c * 0.4 + h * 0.07; parts.add(Pair(b, footstep(sd + h * 50 + c, 3, 0.7).g(0.7))); parts.add(Pair(b + 0.11, footstep(sd + 200 + h * 50 + c, 3, 0.8).g(0.6))); parts.add(Pair(b + 0.22, footstep(sd + 400 + h * 50 + c, 3, 0.75).g(0.7))) }; layer(4.0, *parts.toTypedArray()) }
    sc("bt_battle", "Battle ambience", "Ancient and battle") { layer(6.0, Pair(0.0, babble(nx(), 6.0, 20, 90.0, 240.0, 0.25, 1.0, false, true)), Pair(0.0, crackles(6.0, nx(), 6.0, 0.7, 50.0, 1.0)), Pair(0.0, chainsSound(nx(), 6.0, 6, 1.0, false).g(0.5))) }
    sc("bt_siege", "Siege", "Ancient and battle") { layer(6.0, Pair(0.0, rocks(6.0, nx(), 14, 0.3, 1.2)), Pair(0.0, pulses(6, 1.0, thud(55.0, nx()).g(1.2))), Pair(0.0, babble(nx(), 6.0, 10, 90.0, 240.0, 0.25, 1.0, false, true).g(0.5))) }
    sc("bt_ram", "Battering ram", "Ancient and battle") { val r = layer(1.0, Pair(0.0, thud(45.0, nx()).g(1.6)), Pair(0.05, rocks(0.8, nx(), 5, 0.4, 0.8)), Pair(0.0, noise(0.5, nx(), { 0.1 }, { hit(it, 6.0) * 1.5 }))); pulses(3, 1.3, r) }
    sc("bt_spear", "Spear thrown", "Ancient and battle") { layer(1.4, Pair(0.0, swoosh(0.7, nx(), 500.0, 2500.0, 1.2, 1.8)), Pair(0.7, thud(230.0, nx()).g(0.7)), Pair(0.75, tone(0.6, { 400.0 + 25.0 * sin(it * 55.0) }, { hit(it, 6.0) * 0.4 }))) }
    sc("bt_gong", "Ancient gong", "Ancient and battle") { bellTone(70.0, 6.0, 0.7, doubleArrayOf(1.0, 1.5, 2.1, 2.8, 3.4)) }
    sc("bt_temple", "Temple bell", "Ancient and battle") { bellTone(260.0, 6.0, 0.9, doubleArrayOf(1.0, 2.0, 2.4, 3.0, 4.1)) }
    sc("bt_lute", "Lute strum", "Ancient and battle") { val parts = ArrayList<Pair<Double, FloatArray>>(); val n = doubleArrayOf(196.0, 247.0, 294.0, 392.0); for ((i, f) in n.withIndex()) parts.add(Pair(i * 0.04, pluck(f, 2.0, 2.5))); layer(2.2, *parts.toTypedArray()) }
    sc("bt_flute", "Wooden flute (approx)", "Ancient and battle") { tone(4.0, { (if (it < 1.5) 660.0 else if (it < 2.8) 784.0 else 587.0) + 6.0 * sin(it * 30.0) }, { bell((it % 1.4) / 1.4) * 0.4 + 0.1 }, 0.1) }
    sc("bt_torch_hall", "Torch-lit hall", "Ancient and battle") { layer(5.0, Pair(0.0, crackles(5.0, nx(), 12.0, 0.5, 80.0, 0.9)), Pair(0.0, noise(5.0, nx(), { 0.04 }, { 0.9 })), Pair(0.0, dripping(nx(), 5.0, 1.5, 500.0, 900.0, true).g(0.5))) }

    // ---------------------------------------------------------------- BODY (22)
    sc("bd_heart", "Calm heartbeat", "Body") { val b = layer(1.2, Pair(0.0, tone(0.25, { 60.0 }, { hit(it, 20.0) })), Pair(0.22, tone(0.25, { 50.0 }, { hit(it, 22.0) * 0.7 }))); pulses(5, 1.2, b) }
    sc("bd_heart_fast", "Racing heart", "Body") { val b = layer(0.5, Pair(0.0, tone(0.2, { 65.0 }, { hit(it, 25.0) })), Pair(0.12, tone(0.2, { 55.0 }, { hit(it, 27.0) * 0.7 }))); pulses(12, 0.45, b) }
    sc("bd_heart_slow", "Slow heartbeat", "Body") { val b = layer(1.8, Pair(0.0, tone(0.3, { 55.0 }, { hit(it, 16.0) })), Pair(0.28, tone(0.3, { 45.0 }, { hit(it, 18.0) * 0.7 }))); pulses(4, 1.8, b) }
    sc("bd_monitor", "Heart monitor beeps", "Body") { pulses(6, 1.0, beep(1000.0, 0.12)) }
    sc("bd_flatline", "Flatline", "Body") { tone(4.0, { 1000.0 }, { 0.4 }) }
    sc("bd_breath_calm", "Calm breathing", "Body") { noise(6.0, nx(), { 0.2 }, { bell((it % 3.0) / 3.0) * 1.0 }) }
    sc("bd_breath_heavy", "Heavy breathing", "Body") { noise(5.0, nx(), { 0.25 }, { bell((it % 1.6) / 1.6) * 1.5 }) }
    sc("bd_pant", "Panting", "Body") { noise(4.0, nx(), { 0.3 }, { bell((it % 0.6) / 0.6) * 1.5 }) }
    sc("bd_gasp", "Gasp", "Body") { noise(0.7, nx(), { 0.3 }, { (it / 0.7) * exp(-(it / 0.7) * 3.0) * 6.0 }) }
    sc("bd_sigh", "Sigh", "Body") { noise(1.8, nx(), { 0.15 }, { bell(it / 1.8) * 1.6 }) }
    sc("bd_cough", "Cough (approx)", "Body") { layer(1.5, Pair(0.0, noise(0.25, nx(), { 0.25 }, { hit(it, 12.0) * 2.5 })), Pair(0.0, tone(0.25, { 200.0 }, { hit(it, 12.0) * 0.4 }, 0.8)), Pair(0.35, noise(0.25, nx(), { 0.25 }, { hit(it, 12.0) * 2.0 }))) }
    sc("bd_sneeze", "Sneeze (approx)", "Body") { layer(1.5, Pair(0.0, noise(0.4, nx(), { 0.4 }, { (it / 0.4) * 1.0 }, true)), Pair(0.4, noise(0.3, nx(), { 0.3 }, { hit(it, 10.0) * 3.0 }))) }
    sc("bd_swallow", "Swallow (approx)", "Body") { tone(0.3, { 300.0 - 150.0 * it / 0.3 }, { bell(it / 0.3) * 0.7 }, 0.3) }
    sc("bd_stomach", "Stomach rumble (approx)", "Body") { layer(3.0, Pair(0.0, noise(3.0, nx(), { 0.015 }, { (0.5 + 0.5 * sin(it * 9.0)) * bell(it / 3.0) * 3.0 })), Pair(0.0, tone(3.0, { 90.0 + 40.0 * sin(it * 5.0) }, { bell(it / 3.0) * 0.3 }))) }
    sc("bd_bone", "Bones cracking", "Body") { layer(1.5, Pair(0.0, crackles(1.5, nx(), 6.0, 0.5, 60.0, 1.4)), Pair(0.0, noise(1.5, nx(), { 0.1 }, { 0.1 })) ) }
    sc("bd_snap", "Finger snap", "Body") { layer(0.4, Pair(0.0, resNoise(0.1, nx(), 2300.0, 2.5) { hit(it, 50.0) * 3.0 }), Pair(0.0, tone(0.1, { 800.0 }, { hit(it, 60.0) * 0.4 }))) }
    sc("bd_clap", "Single clap", "Body") { layer(0.5, Pair(0.0, noise(0.15, nx(), { 0.5 }, { hit(it, 30.0) * 2.0 }, true)), Pair(0.0, resNoise(0.2, nx(), 1500.0, 1.0) { hit(it, 20.0) * 1.5 })) }
    sc("bd_claps", "Few claps", "Body") { val c = layer(0.3, Pair(0.0, noise(0.1, nx(), { 0.5 }, { hit(it, 30.0) * 2.0 }, true)), Pair(0.0, resNoise(0.15, nx(), 1500.0, 1.0) { hit(it, 20.0) * 1.5 })); pulses(4, 0.35, c) }
    sc("bd_rub", "Hands rubbing", "Body") { noise(1.5, nx(), { 0.3 }, { (0.5 + 0.5 * sin(it * 20.0)) * 0.8 }, true) }
    sc("bd_whistle", "Whistling", "Body") { tone(2.5, { 1500.0 + 500.0 * sin(it * 2.0) + 10.0 * sin(it * 30.0) }, { bell(it / 2.5) * 0.4 + 0.1 }, 0.05) }
    sc("bd_blood", "Blood rushing", "Body") { noise(4.0, nx(), { 0.03 }, { 1.0 + 0.8 * sin(it * 2.0 * PI * 1.1) }) }

    // ---------------------------------------------------------------- MAGIC (26)
    sc("mg_sparkle", "Sparkle", "Magic") { twinkles(2.5, nx(), 20, 2500.0, 6000.0) }
    sc("mg_sparkle_long", "Long sparkle", "Magic") { twinkles(5.0, nx(), 40, 2000.0, 6500.0) }
    sc("mg_dust", "Fairy dust", "Magic") { twinkles(3.0, nx(), 30, 3500.0, 7500.0).g(0.8) }
    sc("mg_chime", "Magic chime", "Magic") { arp(doubleArrayOf(784.0, 988.0, 1175.0, 1568.0, 1976.0), 0.09, 1.2) }
    sc("mg_chime_down", "Falling chime", "Magic") { arp(doubleArrayOf(1976.0, 1568.0, 1175.0, 988.0, 784.0), 0.09, 1.2) }
    sc("mg_cast", "Spell cast", "Magic") { layer(2.5, Pair(0.0, swoosh(1.2, nx(), 400.0, 4000.0, 1.0, 1.6)), Pair(0.9, twinkles(1.6, nx(), 14, 2500.0, 6000.0))) }
    sc("mg_hit", "Spell hit", "Magic") { layer(1.8, Pair(0.0, thud(90.0, nx()).g(1.0)), Pair(0.0, twinkles(1.8, nx(), 14, 1500.0, 5000.0)), Pair(0.0, noise(0.5, nx(), { 0.4 }, { hit(it, 8.0) }, true))) }
    sc("mg_fireball", "Fireball", "Magic") { layer(3.0, Pair(0.0, swoosh(1.5, nx(), 200.0, 1500.0, 0.8, 2.0)), Pair(0.0, crackles(3.0, nx(), 40.0, 0.5, 80.0, 1.0)), Pair(1.4, thud(55.0, nx()).g(1.4)), Pair(1.4, noise(1.5, nx(), { 0.08 }, { hit(it, 3.0) * 2.5 }))) }
    sc("mg_ice", "Ice spell", "Magic") { layer(2.5, Pair(0.0, twinkles(2.5, nx(), 24, 3500.0, 8000.0)), Pair(0.0, crackles(2.5, nx(), 20.0, 0.8, 120.0, 0.8)), Pair(0.0, swoosh(1.0, nx(), 4000.0, 1500.0, 1.0, 1.0))) }
    sc("mg_lightning", "Lightning spell", "Magic") { layer(2.0, Pair(0.0, crackles(2.0, nx(), 90.0, 0.8, 70.0, 1.4)), Pair(0.0, noise(0.4, nx(), { 0.6 }, { hit(it, 8.0) * 2.0 }, true)), Pair(0.0, tone(2.0, { 120.0 }, { hit(it, 2.0) * 0.4 }, 0.8, 0.6))) }
    sc("mg_heal", "Healing", "Magic") { layer(3.5, Pair(0.0, arp(doubleArrayOf(392.0, 494.0, 587.0, 784.0), 0.18, 1.8)), Pair(0.0, tone(3.5, { 392.0 }, { bell(it / 3.5) * 0.15 }, 0.3)), Pair(0.0, twinkles(3.5, nx(), 14, 3000.0, 6000.0).g(0.5))) }
    sc("mg_powerup", "Power up", "Magic") { layer(2.5, Pair(0.0, tone(2.0, { 200.0 * Math.pow(6.0, it / 2.0) }, { (it / 2.0) * 0.5 }, 0.4, 0.2)), Pair(2.0, twinkles(1.0, nx(), 10, 3000.0, 6000.0))) }
    sc("mg_charge", "Magic charging", "Magic") { layer(3.0, Pair(0.0, tone(3.0, { 150.0 + 450.0 * (it / 3.0) }, { (it / 3.0) * 0.6 }, 0.5, 0.3)), Pair(0.0, sweepNoise(3.0, nx(), 300.0, 4000.0, 1.0) { (it / 3.0) })) }
    sc("mg_portal", "Portal", "Magic") { layer(4.0, Pair(0.0, tone(4.0, { 160.0 + 60.0 * sin(it * 3.0) }, { bell(it / 4.0) * 0.5 }, 0.6, 0.4)), Pair(0.0, noise(4.0, nx(), { 0.06 + 0.03 * sin(it * 2.0) }, { bell(it / 4.0) * 2.0 })), Pair(0.0, twinkles(4.0, nx(), 12, 2000.0, 5000.0).g(0.4))) }
    sc("mg_teleport", "Teleport", "Magic") { layer(1.8, Pair(0.0, tone(0.8, { 300.0 * Math.pow(8.0, it / 0.8) }, { bell(it / 0.8) * 0.5 }, 0.3)), Pair(0.7, tone(0.8, { 2400.0 / Math.pow(8.0, it / 0.8) }, { bell(it / 0.8) * 0.5 }, 0.3)), Pair(0.6, twinkles(1.0, nx(), 8, 3000.0, 7000.0))) }
    sc("mg_shield", "Magic shield", "Magic") { layer(3.0, Pair(0.0, tone(3.0, { 330.0 }, { bell(it / 3.0) * 0.4 * (0.7 + 0.3 * sin(it * 20.0)) }, 0.4)), Pair(0.0, tone(3.0, { 335.0 }, { bell(it / 3.0) * 0.4 }, 0.4)), Pair(0.0, twinkles(3.0, nx(), 8, 3000.0, 5000.0).g(0.4))) }
    sc("mg_dark", "Dark magic", "Magic") { layer(4.0, Pair(0.0, tone(4.0, { 90.0 - 30.0 * it / 4.0 + 6.0 * sin(it * 14.0) }, { bell(it / 4.0) * 0.8 }, 0.9, 0.8)), Pair(0.0, noise(4.0, nx(), { 0.05 }, { bell(it / 4.0) * 1.5 })), Pair(0.0, swoosh(4.0, nx(), 1500.0, 200.0, 1.0, 0.6))) }
    sc("mg_summon", "Summoning", "Magic") { layer(5.0, Pair(0.0, tone(4.0, { 60.0 + 150.0 * (it / 4.0) }, { (it / 4.0) * 0.6 }, 0.8, 0.6)), Pair(0.0, twinkles(4.0, nx(), 14, 1500.0, 4000.0).g(0.5)), Pair(4.0, thud(50.0, nx()).g(1.4)), Pair(4.0, bellTone(220.0, 1.0, 2.0).g(0.5))) }
    sc("mg_enchant", "Enchanting shimmer", "Magic") { layer(4.0, Pair(0.0, twinkles(4.0, nx(), 30, 2500.0, 7000.0)), Pair(0.0, tone(4.0, { 523.0 }, { bell(it / 4.0) * 0.12 }, 0.3))) }
    sc("mg_wand", "Wand wave", "Magic") { layer(1.5, Pair(0.0, swoosh(0.5, nx(), 1500.0, 5000.0, 1.3, 1.3)), Pair(0.3, twinkles(1.2, nx(), 8, 3000.0, 7000.0))) }
    sc("mg_fizzle", "Spell fizzle", "Magic") { layer(1.8, Pair(0.0, tone(1.2, { 1200.0 * exp(-it * 2.0) + 100.0 }, { hit(it, 3.0) * 0.5 }, 0.3)), Pair(0.0, crackles(1.5, nx(), 30.0, 0.7, 90.0, 0.7))) }
    sc("mg_potion", "Bubbling potion", "Magic") { layer(5.0, Pair(0.0, dripping(nx(), 5.0, 0.1, 300.0, 900.0, false)), Pair(0.0, noise(5.0, nx(), { 0.1 }, { 0.4 })), Pair(0.0, twinkles(5.0, nx(), 6, 2000.0, 4000.0).g(0.3))) }
    sc("mg_crystal", "Crystal hum", "Magic") { layer(5.0, Pair(0.0, bellTone(880.0, 5.0, 0.6, doubleArrayOf(1.0, 2.0, 3.0, 4.01))), Pair(0.0, tone(5.0, { 440.0 }, { bell(it / 5.0) * 0.1 })) ) }
    sc("mg_aura", "Mystic aura", "Magic") { layer(6.0, Pair(0.0, drone(6.0, 196.0, 0.004, 0.2).g(0.6)), Pair(0.0, twinkles(6.0, nx(), 12, 2500.0, 5000.0).g(0.4))) }
    sc("mg_timewarp", "Time warp", "Magic") { layer(3.0, Pair(0.0, tone(3.0, { 400.0 * Math.pow(0.25, it / 3.0) + 60.0 * sin(it * 12.0) }, { bell(it / 3.0) * 0.5 }, 0.5)), Pair(0.0, swoosh(3.0, nx(), 3000.0, 300.0, 0.9, 1.4))) }
    sc("mg_curse", "Curse", "Magic") { layer(4.0, Pair(0.0, tone(4.0, { 120.0 + 40.0 * sin(it * 2.0) }, { bell(it / 4.0) * 0.7 }, 0.9, 0.7)), Pair(0.0, resNoise(4.0, nx(), 900.0, 4.0) { bell(it / 4.0) * 1.2 })) }

    // ---------------------------------------------------------------- SCI-FI (28)
    sc("sf_laser", "Laser shot", "Sci-fi") { tone(0.4, { 3000.0 * exp(-it * 9.0) + 200.0 }, { hit(it, 7.0) * 0.8 }, 0.4) }
    sc("sf_laser_long", "Long laser blast", "Sci-fi") { tone(0.8, { 2500.0 * exp(-it * 4.0) + 250.0 }, { hit(it, 3.0) * 0.8 }, 0.5, 0.3) }
    sc("sf_laser_rapid", "Rapid laser fire", "Sci-fi") { pulses(8, 0.12, tone(0.15, { 2800.0 * exp(-it * 14.0) + 300.0 }, { hit(it, 14.0) * 0.8 }, 0.4)) }
    sc("sf_blaster", "Blaster", "Sci-fi") { layer(0.8, Pair(0.0, tone(0.5, { 1500.0 * exp(-it * 8.0) + 150.0 }, { hit(it, 6.0) * 0.8 }, 0.7, 0.5)), Pair(0.0, noise(0.2, nx(), { 0.5 }, { hit(it, 20.0) }, true))) }
    sc("sf_plasma", "Plasma hit", "Sci-fi") { layer(1.2, Pair(0.0, noise(0.8, nx(), { 0.3 }, { hit(it, 5.0) * 1.5 })), Pair(0.0, tone(1.0, { 800.0 * exp(-it * 3.0) + 80.0 }, { hit(it, 4.0) * 0.6 }, 0.6))) }
    sc("sf_charge", "Weapon charging", "Sci-fi") { tone(2.0, { 300.0 * Math.pow(6.0, it / 2.0) }, { (it / 2.0) * 0.6 }, 0.5, 0.3) }
    sc("sf_forcefield", "Force field", "Sci-fi") { layer(4.0, Pair(0.0, tone(4.0, { 240.0 }, { 0.4 * (0.7 + 0.3 * sin(it * 25.0)) }, 0.4)), Pair(0.0, tone(4.0, { 246.0 }, { 0.4 }, 0.4)), Pair(0.0, noise(4.0, nx(), { 0.3 }, { 0.15 }, true))) }
    sc("sf_hit_shield", "Shield impact", "Sci-fi") { layer(1.5, Pair(0.0, tone(1.0, { 500.0 * exp(-it * 2.0) + 120.0 }, { hit(it, 4.0) * 0.8 }, 0.5)), Pair(0.0, twinkles(1.5, nx(), 8, 3000.0, 7000.0).g(0.4)), Pair(0.0, noise(0.2, nx(), { 0.5 }, { hit(it, 20.0) }, true))) }
    sc("sf_ship_hum", "Spaceship hum", "Sci-fi") { layer(5.0, Pair(0.0, tone(5.0, { 70.0 }, { 0.6 }, 0.7, 0.5)), Pair(0.0, noise(5.0, nx(), { 0.05 }, { 0.8 })), Pair(0.0, tone(5.0, { 71.0 }, { 0.4 }, 0.5))) }
    sc("sf_engine", "Spaceship engine", "Sci-fi") { layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.04 }, { 2.0 + 0.3 * sin(it * 5.0) })), Pair(0.0, tone(5.0, { 45.0 }, { 0.6 }, 0.8, 0.6))) }
    sc("sf_warp", "Warp jump", "Sci-fi") { layer(3.0, Pair(0.0, tone(2.0, { 100.0 * Math.pow(30.0, it / 2.0) }, { (it / 2.0) * 0.5 }, 0.5)), Pair(0.0, sweepNoise(2.0, nx(), 200.0, 6000.0, 0.8) { it / 2.0 }), Pair(2.0, noise(0.8, nx(), { 0.3 }, { hit(it, 5.0) * 2.0 }))) }
    sc("sf_hyper", "Hyperspace", "Sci-fi") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.1 + 0.05 * sin(it * 6.0) }, { bell(it / 4.0) * 2.5 })), Pair(0.0, tone(4.0, { 200.0 + 800.0 * bell(it / 4.0) }, { bell(it / 4.0) * 0.4 }, 0.5))) }
    sc("sf_door", "Sci-fi door", "Sci-fi") { layer(1.4, Pair(0.0, noise(0.9, nx(), { 0.5 }, { bell(it / 0.9) * 1.0 }, true)), Pair(0.0, tone(0.8, { 200.0 + 300.0 * it / 0.8 }, { bell(it / 0.8) * 0.3 }, 0.5)), Pair(0.9, thud(180.0, nx()).g(0.4))) }
    sc("sf_airlock", "Airlock", "Sci-fi") { layer(3.5, Pair(0.0, thud(70.0, nx()).g(0.8)), Pair(0.4, noise(2.0, nx(), { 0.5 }, { exp(-it * 1.2) * 1.2 }, true)), Pair(2.4, thud(90.0, nx()).g(0.6))) }
    sc("sf_cryo", "Cryo hiss", "Sci-fi") { layer(3.0, Pair(0.0, noise(3.0, nx(), { 0.6 }, { exp(-it * 0.8) * 1.2 }, true)), Pair(0.0, twinkles(3.0, nx(), 8, 3000.0, 6000.0).g(0.3))) }
    sc("sf_alien", "Alien ambience", "Sci-fi") { val sd = nx(); layer(6.0, Pair(0.0, resNoise(6.0, sd, 300.0, 12.0) { 1.2 * (0.5 + 0.5 * sin(it * 0.9)) }), Pair(0.0, resNoise(6.0, sd + 1, 700.0, 18.0) { 1.0 * (0.5 + 0.5 * sin(it * 1.3)) }), Pair(0.0, drone(6.0, 65.0, 0.02, 0.4).g(0.5))) }
    sc("sf_alien_call", "Alien call (approx)", "Sci-fi") { tone(2.0, { 800.0 + 500.0 * sin(it * 6.0) + 300.0 * sin(it * 23.0) }, { bell(it / 2.0) * 0.5 }, 0.5, 0.3) }
    sc("sf_blips", "Computer blips", "Sci-fi") { val r = java.util.Random(nx()); val parts = ArrayList<Pair<Double, FloatArray>>(); for (c in 0 until 20) parts.add(Pair(c * 0.1 + r.nextDouble() * 0.05, beep(600.0 + r.nextInt(10) * 200.0, 0.05))); layer(2.5, *parts.toTypedArray()) }
    sc("sf_radar", "Radar ping", "Sci-fi") { val p = tone(1.0, { 1400.0 }, { hit(it, 5.0) * 0.8 }); layer(6.0, Pair(0.0, p), Pair(2.0, p.g(0.8)), Pair(4.0, p.g(0.6))) }
    sc("sf_sonar", "Sonar", "Sci-fi") { val p = echoes(tone(0.6, { 900.0 }, { hit(it, 6.0) * 0.8 }), 1.5, Pair(0.5, 0.4), Pair(1.0, 0.2)); layer(6.0, Pair(0.0, p), Pair(3.0, p)) }
    sc("sf_teleporter", "Teleporter", "Sci-fi") { layer(3.0, Pair(0.0, tone(2.0, { 200.0 + 1600.0 * (it / 2.0) + 40.0 * sin(it * 40.0) }, { bell(it / 2.0) * 0.5 }, 0.4)), Pair(0.0, twinkles(3.0, nx(), 22, 2000.0, 7000.0).g(0.5))) }
    sc("sf_scan", "Body scanner", "Sci-fi") { tone(2.5, { 500.0 + 700.0 * bell((it % 1.25) / 1.25) }, { 0.4 }, 0.3) }
    sc("sf_reactor", "Reactor hum", "Sci-fi") { layer(6.0, Pair(0.0, tone(6.0, { 55.0 + 3.0 * sin(it * 0.7) }, { 0.7 }, 0.7, 0.5)), Pair(0.0, noise(6.0, nx(), { 0.04 }, { 0.8 }))) }
    sc("sf_red_alert", "Red alert", "Sci-fi") { tone(5.0, { if ((it * 1.5).toInt() % 2 == 0) 440.0 else 330.0 }, { 0.5 }, 0.6, 0.4) }
    sc("sf_glitch", "Cyber glitch", "Sci-fi") { val sd = nx(); val r = java.util.Random(sd); val parts = ArrayList<Pair<Double, FloatArray>>(); for (c in 0 until 14) parts.add(Pair(r.nextDouble() * 1.6, noise(0.04 + r.nextDouble() * 0.08, sd + c, { 0.3 + r.nextDouble() * 0.5 }, { 1.0 }, true))); layer(2.0, *parts.toTypedArray(), Pair(0.0, tone(2.0, { 150.0 + 100.0 * (if ((it * 12.0).toInt() % 2 == 0) 1 else 0) }, { 0.1 }, 0.9))) }
    sc("sf_android", "Android movement", "Sci-fi") { layer(2.0, Pair(0.0, pulses(5, 0.35, tone(0.3, { 280.0 + 400.0 * bell(it / 0.3) }, { bell(it / 0.3) * 0.4 }, 0.5))), Pair(0.0, noise(2.0, nx(), { 0.3 }, { 0.1 }, true))) }
    sc("sf_space", "Deep space", "Sci-fi") { layer(7.0, Pair(0.0, drone(7.0, 40.0, 0.01, 0.3).g(0.7)), Pair(0.0, noise(7.0, nx(), { 0.004 }, { 1.5 }))) }
    sc("sf_blackhole", "Black hole", "Sci-fi") { layer(6.0, Pair(0.0, tone(6.0, { 150.0 * exp(-it * 0.5) + 25.0 }, { (0.4 + 0.6 * (it / 6.0)) * 0.7 }, 0.8, 0.5)), Pair(0.0, noise(6.0, nx(), { 0.03 }, { 1.5 * (it / 6.0) + 0.3 }))) }
    sc("sf_asteroid", "Asteroid passing", "Sci-fi") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.03 + 0.05 * bell(it / 4.0) }, { bell(it / 4.0) * 3.0 })), Pair(0.0, tone(4.0, { 60.0 - 15.0 * it / 4.0 }, { bell(it / 4.0) * 0.5 }, 0.5))) }
}
