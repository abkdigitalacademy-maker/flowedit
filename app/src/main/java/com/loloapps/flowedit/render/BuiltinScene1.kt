package com.loloapps.flowedit.render

import com.loloapps.flowedit.SoundKind
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Build 58: about 250 more scene sounds (weather, snow, ambiences, water, fire, earth, birds, footsteps, doors). All made by maths. */
internal fun BuiltinSounds.registerScene1() {
    val sk = SoundKind.SCENE
    var seedCounter = 9000L
    fun nx(): Long { seedCounter += 37; return seedCounter }
    fun sc(id: String, label: String, group: String, make: () -> FloatArray) =
        add("s1_$id", label, sk, group) { seedCounter = (id.hashCode().toLong() and 0xFFFFFFL) + 100000L; make() }

    // ---------------------------------------------------------------- shared little makers
    fun gate(sec: Double, f: Double, rate: Double): FloatArray =
        tone(sec, { f }, { (if ((it * rate).toInt() % 4 < 2) 0.5 else 0.0) * (if (it % 0.8 < 0.5) 1.0 else 0.0) })

    fun chirps(sec: Double, sd: Long, count: Int, lo: Double, hi: Double, dur: Double, trill: Double): FloatArray {
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) {
            val f = lo + r.nextDouble() * (hi - lo)
            val d = dur * (0.6 + r.nextDouble() * 0.8)
            val tr = trill * (0.5 + r.nextDouble())
            val notes = 2 + r.nextInt(3)
            val phrase = ArrayList<Pair<Double, FloatArray>>()
            for (k in 0 until notes) {
                val ff = f * (1.0 + 0.12 * k * (if (r.nextBoolean()) 1 else -1))
                phrase.add(Pair(k * d * 1.15, tone(d, { ff + ff * 0.18 * sin(it * tr) + ff * 0.1 * (it / d) }, { bell(it / d) * 0.6 })))
            }
            parts.add(Pair(r.nextDouble() * (sec - 0.8).coerceAtLeast(0.1), layer(d * notes * 1.2 + 0.1, *phrase.toTypedArray())))
        }
        return layer(sec, *parts.toTypedArray())
    }

    fun frogs(sec: Double, sd: Long, count: Int, f: Double): FloatArray {
        val r = java.util.Random(sd)
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) {
            val ff = f * (0.85 + r.nextDouble() * 0.3)
            val d = 0.09 + r.nextDouble() * 0.05
            parts.add(Pair(r.nextDouble() * (sec - 0.5), tone(d * 2, { ff * (1.0 + 0.4 * sin(it * 55.0)) }, { bell(it / (d * 2)) * 0.7 }, 0.6, 0.3)))
        }
        return layer(sec, *parts.toTypedArray())
    }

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

    fun tick(sd: Long, f: Double): FloatArray = resNoise(0.05, sd, f, 3.0) { hit(it, 110.0) * 2.0 }

    fun ticks(count: Int, gap: Double, sd: Long, f: Double): FloatArray {
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until count) parts.add(Pair(c * gap, tick(sd + c, if (c % 2 == 0) f else f * 0.85)))
        return layer(count * gap + 0.1, *parts.toTypedArray())
    }

    fun thud(low: Double, sd: Long): FloatArray = layer(
        0.6,
        Pair(0.0, tone(0.4, { low * (1.0 - 0.5 * it / 0.4) }, { hit(it, 16.0) * 1.3 })),
        Pair(0.0, resNoise(0.2, sd, 300.0, 1.0) { hit(it, 25.0) * 2.5 })
    )

    fun creak(sec: Double, f: Double, wob: Double): FloatArray =
        tone(sec, { f - 0.4 * f * bell(it / sec) + f * 0.12 * sin(it * wob) }, { bell(it / sec) * 0.5 }, 0.7, 0.5)

    fun swell(sec: Double, sd: Long, k: Double, peakAt: Double): FloatArray =
        noise(sec, sd, { k }, { val x = it / sec; (if (x < peakAt) x / peakAt else (1 - x) / (1 - peakAt)) * 3.0 })

    // ---------------------------------------------------------------- WIND (18)
    class W(val id: String, val label: String, val k: Double, val kv: Double, val rate: Double, val gust: Double, val whistle: Double, val sec: Double)
    val winds = listOf(
        W("breeze", "Light breeze", 0.010, 0.006, 0.7, 5.0, 0.0, 4.0),
        W("gentle", "Gentle breeze", 0.014, 0.008, 0.9, 5.0, 0.0, 4.0),
        W("soft_gust", "Soft gusts", 0.016, 0.012, 1.4, 5.0, 0.0, 4.5),
        W("strong_gust", "Strong gusts", 0.04, 0.03, 1.8, 4.0, 0.0, 4.5),
        W("howl", "Howling wind", 0.05, 0.03, 1.2, 4.0, 700.0, 5.0),
        W("whistle", "Whistling wind", 0.03, 0.02, 1.0, 4.0, 1300.0, 4.5),
        W("high_whistle", "High whistle through a gap", 0.025, 0.015, 1.5, 4.0, 2100.0, 4.0),
        W("trees", "Wind in the trees", 0.09, 0.05, 1.3, 2.5, 0.0, 4.5),
        W("leaves", "Leaves rustling", 0.2, 0.08, 1.7, 1.2, 0.0, 4.0),
        W("grass", "Wind over grass", 0.12, 0.05, 1.0, 1.8, 0.0, 4.0),
        W("canyon", "Canyon wind", 0.03, 0.02, 0.8, 4.5, 450.0, 5.0),
        W("desert", "Desert wind", 0.07, 0.04, 0.9, 3.0, 0.0, 5.0),
        W("mountain", "Mountain wind", 0.04, 0.03, 0.7, 4.5, 900.0, 5.0),
        W("storm", "Storm wind", 0.07, 0.05, 2.1, 4.0, 600.0, 5.0),
        W("cold", "Cold wind", 0.035, 0.02, 1.1, 4.0, 1000.0, 4.5),
        W("hurricane", "Hurricane wind", 0.12, 0.06, 2.4, 3.5, 500.0, 5.0),
        W("tunnel", "Wind in a tunnel", 0.02, 0.01, 0.6, 5.0, 300.0, 4.5),
        W("far", "Far-off wind", 0.008, 0.004, 0.5, 6.0, 0.0, 4.5)
    )
    for (w in winds) {
        val sd = nx()
        sc("wind_${w.id}", w.label, "Wind") {
            val base = noise(w.sec, sd, { w.k + w.kv * sin(it * w.rate * 1.3) + w.kv * 0.6 * sin(it * w.rate * 3.1) }, { (0.55 + 0.45 * sin(it * w.rate)) * w.gust })
            if (w.whistle > 0.0) layer(w.sec, Pair(0.0, base), Pair(0.0, resNoise(w.sec, sd + 1, w.whistle, 25.0) { (0.5 + 0.5 * sin(it * w.rate * 0.8)) * 1.6 }))
            else base
        }
    }

    // ---------------------------------------------------------------- RAIN (14)
    class R(val id: String, val label: String, val k: Double, val lvl: Double, val patter: Double, val resF: Double, val resQ: Double, val low: Double)
    val rains = listOf(
        R("drizzle", "Drizzle", 0.6, 0.25, 12.0, 0.0, 1.0, 0.0),
        R("light", "Light rain", 0.5, 0.4, 30.0, 0.0, 1.0, 0.0),
        R("steady", "Steady rain", 0.45, 0.6, 60.0, 0.0, 1.0, 0.0),
        R("heavy", "Heavy rain", 0.4, 0.9, 90.0, 0.0, 1.0, 1.0),
        R("downpour", "Downpour", 0.35, 1.2, 130.0, 0.0, 1.0, 2.0),
        R("roof", "Rain on a roof", 0.45, 0.5, 70.0, 900.0, 2.0, 0.5),
        R("tin", "Rain on a tin roof", 0.5, 0.4, 80.0, 2200.0, 3.0, 0.3),
        R("window", "Rain on a window", 0.4, 0.3, 25.0, 1500.0, 4.0, 0.2),
        R("tent", "Rain on a tent", 0.5, 0.45, 55.0, 1100.0, 1.5, 0.3),
        R("leaves", "Rain on leaves", 0.55, 0.4, 70.0, 0.0, 1.0, 0.2),
        R("car", "Rain on a car roof", 0.45, 0.5, 65.0, 600.0, 2.5, 0.8),
        R("pavement", "Rain on pavement", 0.6, 0.6, 85.0, 0.0, 1.0, 0.4),
        R("umbrella", "Rain on an umbrella", 0.5, 0.4, 50.0, 1800.0, 2.5, 0.2),
        R("puddles", "Rain on puddles", 0.55, 0.35, 45.0, 0.0, 1.0, 0.0)
    )
    for (r in rains) {
        val sd = nx()
        sc("rain_${r.id}", r.label, "Rain") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, noise(4.0, sd, { r.k }, { r.lvl }, true)))
            parts.add(Pair(0.0, crackles(4.0, sd + 1, r.patter, 0.6, 150.0, r.lvl * 1.3)))
            if (r.resF > 0.0) parts.add(Pair(0.0, resNoise(4.0, sd + 2, r.resF, r.resQ) { r.lvl * 0.8 }))
            if (r.low > 0.0) parts.add(Pair(0.0, noise(4.0, sd + 3, { 0.05 }, { r.low * 1.2 })))
            if (r.id == "puddles") parts.add(Pair(0.0, dripping(sd + 4, 4.0, 0.12, 500.0, 900.0, false)))
            layer(4.0, *parts.toTypedArray())
        }
    }

    // ---------------------------------------------------------------- THUNDER AND STORMS (10)
    sc("thunder_close", "Thunder, very close", "Thunder and storms") { thunder(nx(), 4.0, 0.07, 4, 1.0, true, 0.0) }
    sc("thunder_near", "Thunder, near", "Thunder and storms") { thunder(nx(), 4.5, 0.05, 4, 0.8, true, 0.15) }
    sc("thunder_roll", "Long rolling thunder", "Thunder and storms") { thunder(nx(), 6.0, 0.04, 6, 0.5, false, 0.3) }
    sc("thunder_far", "Thunder, far away", "Thunder and storms") { thunder(nx(), 5.5, 0.025, 3, 0.7, false, 0.8) }
    sc("thunder_deep", "Deep thunder", "Thunder and storms") { thunder(nx(), 5.0, 0.02, 5, 0.6, false, 0.2) }
    sc("thunder_double", "Double thunder", "Thunder and storms") {
        val a = thunder(nx(), 3.0, 0.05, 3, 1.0, true, 0.0)
        val b = thunder(nx(), 4.0, 0.04, 4, 0.8, true, 0.0)
        layer(6.0, Pair(0.0, a), Pair(2.0, b))
    }
    sc("lightning", "Lightning crack", "Thunder and storms") {
        layer(1.6, Pair(0.0, noise(0.5, nx(), { 0.6 }, { hit(it, 12.0) * 2.5 }, true)), Pair(0.05, thunder(nx(), 1.5, 0.06, 2, 2.0, false, 0.0)))
    }
    sc("storm_rain", "Storm: rain and thunder", "Thunder and storms") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.45 }, { 0.8 }, true)), Pair(0.0, crackles(6.0, sd + 1, 90.0, 0.6, 150.0, 1.0)), Pair(1.2, thunder(sd + 2, 4.5, 0.05, 4, 0.8, true, 0.1)))
    }
    sc("storm_wind", "Storm: wind and thunder", "Thunder and storms") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.06 + 0.04 * sin(it * 2.0) }, { (0.6 + 0.4 * sin(it * 1.5)) * 4.0 })), Pair(0.0, resNoise(6.0, sd + 1, 700.0, 25.0) { 1.5 }), Pair(2.0, thunder(sd + 2, 4.0, 0.04, 4, 0.7, false, 0.1)))
    }
    sc("storm_far", "Distant storm", "Thunder and storms") {
        val sd = nx()
        layer(7.0, Pair(0.0, noise(7.0, sd, { 0.3 }, { 0.15 }, true)), Pair(1.0, thunder(sd + 1, 5.5, 0.02, 3, 0.7, false, 0.9)))
    }

    // ---------------------------------------------------------------- SNOW, ICE AND FOG (14)
    sc("blizzard", "Blizzard", "Snow, ice and fog") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.08 + 0.05 * sin(it * 2.2) }, { (0.6 + 0.4 * sin(it * 1.6)) * 4.0 })), Pair(0.0, resNoise(5.0, sd + 1, 1100.0, 20.0) { 1.4 }), Pair(0.0, noise(5.0, sd + 2, { 0.4 }, { 0.2 }, true)))
    }
    sc("snowfall", "Quiet snowfall", "Snow, ice and fog") { noise(5.0, nx(), { 0.01 }, { 3.0 + sin(it) }) }
    sc("snow_steps", "Footsteps in snow", "Snow, ice and fog") {
        val sd = nx()
        layer(5.0, Pair(0.0, walk(8, 0.55, 1, sd).g(0.6)), Pair(0.0, walk(8, 0.55, 3, sd + 5)))
    }
    sc("snow_run", "Running in snow", "Snow, ice and fog") {
        val sd = nx()
        layer(4.0, Pair(0.0, walk(10, 0.3, 1, sd).g(0.6)), Pair(0.0, walk(10, 0.3, 3, sd + 5)))
    }
    sc("ice_crack", "Ice cracking", "Snow, ice and fog") {
        val sd = nx()
        layer(
            3.0,
            Pair(0.0, crackles(3.0, sd, 7.0, 0.7, 110.0, 1.2)),
            Pair(0.4, tone(0.35, { 2600.0 * exp(-it * 7.0) + 250.0 }, { hit(it, 10.0) * 0.8 })),
            Pair(1.5, tone(0.5, { 2200.0 * exp(-it * 6.0) + 200.0 }, { hit(it, 8.0) * 0.8 }))
        )
    }
    sc("ice_break", "Ice breaking", "Snow, ice and fog") {
        val sd = nx()
        layer(3.0, Pair(0.0, crackles(2.0, sd, 40.0, 0.6, 90.0, 1.2)), Pair(0.0, noise(1.2, sd + 1, { 0.2 }, { hit(it, 5.0) * 2.0 })), Pair(0.3, rocks(2.0, sd + 2, 6, 0.5, 1.0)))
    }
    sc("ice_creak", "Frozen lake creaking", "Snow, ice and fog") {
        tone(3.5, { 220.0 + 160.0 * sin(it * 1.7) + 50.0 * sin(it * 6.0) }, { bell(it / 3.5) * (0.4 + 0.3 * sin(it * 9.0)) }, 0.6, 0.4)
    }
    sc("icicles", "Icicles dripping", "Snow, ice and fog") { dripping(nx(), 4.0, 0.7, 900.0, 1800.0, false) }
    sc("hail", "Hail", "Snow, ice and fog") {
        val sd = nx()
        layer(4.0, Pair(0.0, crackles(4.0, sd, 110.0, 0.7, 200.0, 1.4)), Pair(0.0, noise(4.0, sd + 1, { 0.6 }, { 0.3 }, true)))
    }
    sc("sleet", "Sleet", "Snow, ice and fog") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.55 }, { 0.35 }, true)), Pair(0.0, crackles(4.0, sd + 1, 45.0, 0.7, 180.0, 0.8)))
    }
    sc("fog", "Thick fog", "Snow, ice and fog") { noise(5.0, nx(), { 0.004 }, { 3.0 + 0.5 * sin(it * 0.8) }) }
    sc("mist", "Misty morning", "Snow, ice and fog") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.006 }, { 2.0 })), Pair(0.0, chirps(5.0, sd + 1, 6, 3000.0, 4500.0, 0.09, 60.0).g(0.4)))
    }
    sc("foghorn", "Foghorn", "Snow, ice and fog") {
        layer(5.0, Pair(0.0, tone(2.2, { 110.0 }, { (1 - exp(-it * 8.0)) * exp(-it * 0.7) * 0.8 }, 0.6, 0.4)), Pair(0.0, noise(2.0, nx(), { 0.01 }, { 0.4 })))
    }
    sc("frost", "Frozen silence", "Snow, ice and fog") {
        layer(5.0, Pair(0.0, noise(5.0, nx(), { 0.005 }, { 1.2 })), Pair(2.0, tone(0.5, { 3200.0 }, { bell(it / 0.5) * 0.08 })))
    }

    // ---------------------------------------------------------------- AMBIENCES (22)
    class A(
        val id: String, val label: String, val windK: Double, val windLvl: Double, val birds: Int, val birdLo: Double, val birdHi: Double,
        val cricket: Double, val drips: Double, val low: Double, val water: Double, val frogs: Int, val echo: Boolean
    )
    val ambs = listOf(
        A("forest_day", "Forest by day", 0.05, 1.2, 14, 2500.0, 5000.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("forest_night", "Forest at night", 0.04, 1.0, 0, 0.0, 0.0, 4200.0, 0.0, 0.0, 0.0, 0, false),
        A("jungle", "Jungle", 0.05, 0.8, 20, 3000.0, 6500.0, 5200.0, 1.2, 0.0, 0.0, 4, false),
        A("swamp", "Swamp", 0.03, 0.6, 3, 2000.0, 3500.0, 3800.0, 0.7, 0.5, 0.0, 6, false),
        A("desert_night", "Desert at night", 0.025, 1.0, 0, 0.0, 0.0, 4800.0, 0.0, 0.0, 0.0, 0, false),
        A("desert_day", "Desert by day", 0.06, 1.5, 0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("mountains", "Mountain top", 0.04, 2.5, 1, 2500.0, 3500.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("cave", "Cave", 0.01, 0.2, 0, 0.0, 0.0, 0.0, 1.4, 1.0, 0.0, 0, true),
        A("canyon", "Canyon", 0.03, 2.0, 2, 2200.0, 3200.0, 0.0, 0.0, 0.0, 0.0, 0, true),
        A("meadow", "Meadow", 0.04, 0.8, 10, 3000.0, 5500.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("quiet_night", "Quiet night", 0.01, 0.4, 0, 0.0, 0.0, 4000.0, 0.0, 0.0, 0.0, 0, false),
        A("room_tone", "Empty room", 0.004, 0.8, 0, 0.0, 0.0, 0.0, 0.0, 0.6, 0.0, 0, false),
        A("wasteland", "Wasteland", 0.05, 2.0, 0, 0.0, 0.0, 0.0, 0.0, 0.5, 0.0, 0, false),
        A("dungeon", "Dungeon", 0.008, 0.2, 0, 0.0, 0.0, 0.0, 1.8, 1.2, 0.0, 0, true),
        A("ruins", "Old ruins", 0.03, 1.0, 2, 2500.0, 3800.0, 0.0, 2.0, 0.3, 0.0, 0, true),
        A("tundra", "Tundra", 0.06, 2.5, 0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("lakeside", "Lakeside", 0.03, 0.6, 8, 2500.0, 4500.0, 0.0, 0.0, 0.0, 0.5, 2, false),
        A("seaside", "Seaside", 0.04, 1.0, 5, 1500.0, 2600.0, 0.0, 0.0, 0.0, 1.0, 0, false),
        A("farm", "Farm morning", 0.03, 0.6, 12, 2800.0, 5000.0, 0.0, 0.0, 0.0, 0.0, 0, false),
        A("haunted", "Haunted place", 0.02, 1.8, 0, 0.0, 0.0, 0.0, 1.0, 1.5, 0.0, 0, true),
        A("tunnel", "Underground tunnel", 0.01, 0.4, 0, 0.0, 0.0, 0.0, 1.2, 1.4, 0.0, 0, true),
        A("riverbank", "Riverbank", 0.03, 0.6, 9, 2500.0, 5000.0, 0.0, 0.0, 0.0, 1.0, 1, false)
    )
    for (a in ambs) {
        val sd = nx()
        sc("amb_${a.id}", a.label, "Ambiences") {
            val sec = 6.0
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, noise(sec, sd, { a.windK + 0.02 * sin(it * 0.9) }, { (0.6 + 0.4 * sin(it * 0.7)) * a.windLvl * 2.0 })))
            if (a.birds > 0) parts.add(Pair(0.0, chirps(sec, sd + 1, a.birds, a.birdLo, a.birdHi, 0.09, 60.0)))
            if (a.cricket > 0.0) parts.add(Pair(0.0, gate(sec, a.cricket, 26.0).g(0.7)))
            if (a.drips > 0.0) parts.add(Pair(0.0, dripping(sd + 2, sec, 1.2 / a.drips, 500.0, 1200.0, a.echo)))
            if (a.low > 0.0) parts.add(Pair(0.0, noise(sec, sd + 3, { 0.01 }, { a.low * 2.0 })))
            if (a.water > 0.0) parts.add(Pair(0.0, noise(sec, sd + 4, { 0.02 + 0.03 * bell((it % 5.0) / 5.0) }, { (0.2 + 0.8 * bell((it % 5.0) / 5.0)) * 4.0 * a.water })))
            if (a.frogs > 0) parts.add(Pair(0.0, frogs(sec, sd + 5, a.frogs, 300.0)))
            layer(sec, *parts.toTypedArray())
        }
    }

    // ---------------------------------------------------------------- WATER (32)
    class Fl(val id: String, val label: String, val k: Double, val lvl: Double, val rate: Double, val bub: Double, val rumble: Double)
    val flows = listOf(
        Fl("river_slow", "Slow river", 0.15, 0.5, 9.0, 0.0, 0.3),
        Fl("river", "River", 0.25, 0.7, 14.0, 0.0, 0.4),
        Fl("river_fast", "Fast river", 0.35, 1.0, 20.0, 0.0, 0.5),
        Fl("rapids", "Rapids", 0.4, 1.4, 28.0, 0.0, 1.0),
        Fl("brook", "Babbling brook", 0.3, 0.5, 23.0, 1.0, 0.0),
        Fl("creek", "Creek", 0.28, 0.45, 17.0, 0.6, 0.0),
        Fl("trickle", "Trickling water", 0.2, 0.2, 11.0, 1.2, 0.0),
        Fl("mountain_stream", "Mountain stream", 0.38, 0.7, 26.0, 0.5, 0.2),
        Fl("waterfall_small", "Small waterfall", 0.35, 1.0, 40.0, 0.0, 0.6),
        Fl("waterfall", "Waterfall", 0.4, 1.3, 40.0, 0.0, 1.2),
        Fl("waterfall_big", "Huge waterfall", 0.45, 1.6, 40.0, 0.0, 2.0),
        Fl("waterfall_far", "Distant waterfall", 0.1, 0.6, 40.0, 0.0, 1.2)
    )
    for (f in flows) {
        val sd = nx()
        sc("water_${f.id}", f.label, "Water") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, noise(4.0, sd, { f.k }, { f.lvl * (0.6 + 0.4 * sin(it * f.rate)) })))
            parts.add(Pair(0.0, noise(4.0, sd + 1, { 0.6 }, { f.lvl * 0.2 }, true)))
            if (f.bub > 0.0) parts.add(Pair(0.0, dripping(sd + 2, 4.0, 0.12 / f.bub, 600.0, 1200.0, false)))
            if (f.rumble > 0.0) parts.add(Pair(0.0, noise(4.0, sd + 3, { 0.03 }, { f.rumble * 2.0 })))
            layer(4.0, *parts.toTypedArray())
        }
    }
    sc("water_lake", "Lake lapping", "Water") { noise(5.0, nx(), { 0.03 + 0.04 * bell((it % 2.5) / 2.5) }, { (0.2 + 0.8 * bell((it % 2.5) / 2.5)) * 3.0 }) }
    sc("water_pond", "Pond", "Water") {
        val sd = nx()
        layer(5.0, Pair(0.0, dripping(sd, 5.0, 1.0, 400.0, 800.0, false)), Pair(0.0, gate(5.0, 4300.0, 24.0).g(0.4)), Pair(0.0, frogs(5.0, sd + 1, 3, 280.0).g(0.6)))
    }
    sc("water_fountain", "Fountain", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.5 }, { 0.6 + 0.2 * sin(it * 30.0) }, true)), Pair(0.0, dripping(sd + 1, 4.0, 0.07, 700.0, 1400.0, false)))
    }
    sc("water_pour", "Pouring water", "Water") {
        val sd = nx()
        layer(3.0, Pair(0.0, noise(3.0, sd, { 0.35 + 0.1 * it / 3.0 }, { (1 - exp(-it * 6.0)) * (0.8 - 0.3 * it / 3.0) })), Pair(0.0, dripping(sd + 1, 3.0, 0.06, 500.0 , 1500.0, false)))
    }
    sc("water_splash", "Splash", "Water") {
        val sd = nx()
        layer(1.6, Pair(0.0, noise(1.2, sd, { 0.45 }, { hit(it, 7.0) * 2.5 })), Pair(0.0, noise(0.8, sd + 1, { 0.7 }, { hit(it, 12.0) * 1.2 }, true)), Pair(0.05, droplet(500.0)))
    }
    sc("water_splash_big", "Big splash", "Water") {
        val sd = nx()
        layer(2.5, Pair(0.0, noise(2.2, sd, { 0.25 }, { hit(it, 3.5) * 3.0 })), Pair(0.0, noise(1.5, sd + 1, { 0.6 }, { hit(it, 6.0) * 1.5 }, true)), Pair(0.3, dripping(sd + 2, 2.0, 0.1, 400.0, 900.0, false)))
    }
    sc("water_stone", "Stone dropped in water", "Water") {
        layer(1.5, Pair(0.0, droplet(300.0).g(1.2)), Pair(0.1, noise(0.8, nx(), { 0.3 }, { hit(it, 8.0) * 1.2 })), Pair(0.3, droplet(450.0).g(0.4)))
    }
    sc("water_bubbles", "Bubbling water", "Water") { dripping(nx(), 4.0, 0.1, 500.0, 1500.0, false) }
    sc("water_boil", "Boiling water", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, dripping(sd, 4.0, 0.05, 400.0, 1400.0, false)), Pair(0.0, noise(4.0, sd + 1, { 0.15 }, { 0.8 })))
    }
    sc("water_under", "Underwater", "Water") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.01 }, { 3.5 + sin(it * 0.8) })), Pair(0.0, dripping(sd + 1, 5.0, 0.7, 700.0, 1600.0, false).g(0.5)))
    }
    sc("water_sub", "Submarine ping", "Water") {
        val ping = tone(1.4, { 1250.0 }, { hit(it, 3.5) * 0.8 })
        layer(6.0, Pair(0.0, noise(6.0, nx(), { 0.008 }, { 1.8 })), Pair(0.0, tone(6.0, { 55.0 }, { 0.3 })), Pair(1.0, ping), Pair(4.0, ping.g(0.7)))
    }
    sc("water_rising", "Bubbles rising", "Water") {
        val r = java.util.Random(nx())
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 14) {
            val f = 400.0 + r.nextDouble() * 400.0
            parts.add(Pair(r.nextDouble() * 2.6, tone(0.12, { f * (1.0 + 2.0 * it / 0.12) }, { bell(it / 0.12) * 0.5 })))
        }
        layer(3.0, *parts.toTypedArray())
    }
    sc("water_dive", "Diving in", "Water") {
        val sd = nx()
        layer(3.0, Pair(0.0, noise(1.0, sd, { 0.4 }, { hit(it, 6.0) * 2.5 })), Pair(0.2, dripping(sd + 1, 2.5, 0.08, 400.0, 1200.0, false)), Pair(0.1, noise(2.8, sd + 2, { 0.01 }, { (1 - exp(-it * 4.0)) * exp(-it * 0.8) * 3.0 })))
    }
    sc("water_tap", "Tap running", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.4 }, { 0.7 })), Pair(0.0, resNoise(4.0, sd + 1, 2500.0, 2.0) { 0.7 }))
    }
    sc("water_sink", "Sink dripping", "Water") { dripping(nx(), 4.5, 0.9, 700.0, 1100.0, true) }
    sc("water_shower", "Shower", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.5 }, { 0.8 }, true)), Pair(0.0, crackles(4.0, sd + 1, 70.0, 0.6, 140.0, 0.8)))
    }
    sc("water_puddle", "Stepping in a puddle", "Water") {
        val sd = nx()
        layer(3.0, Pair(0.0, walk(5, 0.5, 3, sd)), Pair(0.0, noise(2.6, sd + 1, { 0.4 }, { 0.5 * bell((it % 0.5) / 0.5) }, true)))
    }
    sc("water_crash", "Big wave crash", "Water") { noise(6.0, nx(), { 0.03 + 0.1 * bell((it % 6.0) / 6.0) }, { (0.1 + 0.9 * bell((it % 6.0) / 6.0) * bell((it % 6.0) / 6.0)) * 6.0 }) }
    sc("water_surf", "Surf", "Water") { noise(6.0, nx(), { 0.05 + 0.06 * bell((it % 3.0) / 3.0) }, { (0.3 + 0.7 * bell((it % 3.0) / 3.0)) * 4.0 }) }
    sc("water_harbour", "Harbour", "Water") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.02 + 0.03 * bell((it % 4.0) / 4.0) }, { (0.2 + 0.8 * bell((it % 4.0) / 4.0)) * 2.5 })), Pair(0.0, tone(6.0, { 70.0 + 5.0 * sin(it * 0.5) }, { 0.15 })), Pair(2.5, bellTone(520.0, 3.0, 1.5).g(0.15)))
    }
    sc("water_ripples", "Shore ripples", "Water") { noise(5.0, nx(), { 0.02 + 0.02 * bell((it % 1.6) / 1.6) }, { (0.3 + 0.7 * bell((it % 1.6) / 1.6)) * 2.0 }) }
    sc("water_sea_storm", "Stormy sea", "Water") { noise(6.0, nx(), { 0.06 + 0.08 * bell((it % 3.5) / 3.5) }, { (0.3 + 0.7 * bell((it % 3.5) / 3.5)) * 6.0 }) }
    sc("water_pipe", "Water in a pipe", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.1 }, { 0.8 })), Pair(0.0, resNoise(4.0, sd + 1, 260.0, 8.0) { 1.0 }))
    }
    sc("water_gutter", "Rain gutter", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.3 }, { 0.5 })), Pair(0.0, dripping(sd + 1, 4.0, 0.1, 500.0, 1000.0, false)))
    }
    sc("water_bucket", "Filling a bucket", "Water") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.3 }, { 0.8 })), Pair(0.0, resNoise(4.0, sd + 1, 300.0 + 0.0, 10.0) { 0.5 }), Pair(0.0, tone(4.0, { 200.0 + 400.0 * it / 4.0 }, { 0.08 })))
    }
    sc("water_swamp_bubbles", "Swamp bubbles", "Water") {
        val sd = nx()
        layer(5.0, Pair(0.0, dripping(sd, 5.0, 0.5, 150.0, 350.0, true)), Pair(0.0, noise(5.0, sd + 1, { 0.01 }, { 1.0 })))
    }

    // ---------------------------------------------------------------- FIRE AND STEAM (24)
    class Fi(val id: String, val label: String, val rate: Double, val decay: Double, val lvl: Double, val roar: Double, val flutter: Double)
    val fires = listOf(
        Fi("small", "Small fire", 10.0, 90.0, 0.8, 0.5, 0.1),
        Fi("camp", "Crackling campfire", 18.0, 80.0, 1.0, 0.7, 0.2),
        Fi("bonfire", "Bonfire", 30.0, 70.0, 1.2, 1.3, 0.3),
        Fi("roaring", "Roaring fire", 40.0, 60.0, 1.3, 2.2, 0.5),
        Fi("fireplace", "Fireplace", 12.0, 100.0, 1.1, 0.5, 0.1),
        Fi("logs", "Burning logs", 22.0, 70.0, 1.1, 1.0, 0.2),
        Fi("embers", "Glowing embers", 4.0, 130.0, 0.9, 0.1, 0.0),
        Fi("torch", "Burning torch", 6.0, 90.0, 0.5, 1.0, 1.0),
        Fi("candle", "Candle flame", 1.0, 160.0, 0.5, 0.15, 0.0),
        Fi("wildfire", "Wildfire", 60.0, 55.0, 1.5, 3.0, 0.8),
        Fi("building", "Burning building", 45.0, 50.0, 1.4, 2.5, 0.6),
        Fi("lava_fire", "Fire and sparks", 25.0, 120.0, 1.3, 0.8, 0.3)
    )
    for (f in fires) {
        val sd = nx()
        sc("fire_${f.id}", f.label, "Fire and steam") {
            val parts = ArrayList<Pair<Double, FloatArray>>()
            parts.add(Pair(0.0, crackles(4.0, sd, f.rate, 0.5, f.decay, f.lvl)))
            parts.add(Pair(0.0, noise(4.0, sd + 1, { 0.03 + 0.02 * f.roar }, { f.roar * (0.7 + 0.3 * sin(it * 5.0)) * (1.0 + f.flutter * sin(it * 23.0)) })))
            layer(4.0, *parts.toTypedArray())
        }
    }
    sc("fire_ignite", "Fire igniting", "Fire and steam") { layer(1.5, Pair(0.0, sweepNoise(1.2, nx(), 400.0, 2500.0, 0.8) { bell(it / 1.2) * 2.0 }), Pair(0.3, crackles(1.2, nx(), 20.0, 0.5, 90.0, 1.0))) }
    sc("fire_match", "Match strike", "Fire and steam") {
        val sd = nx()
        layer(1.5, Pair(0.0, noise(0.25, sd, { 0.6 }, { hit(it, 12.0) * 1.8 }, true)), Pair(0.2, sweepNoise(0.6, sd + 1, 800.0, 3000.0, 0.7) { bell(it / 0.6) * 1.5 }), Pair(0.5, crackles(1.0, sd + 2, 8.0, 0.5, 120.0, 0.6)))
    }
    sc("fire_lighter", "Lighter flick", "Fire and steam") {
        val sd = nx()
        layer(1.2, Pair(0.0, tick(sd, 3000.0)), Pair(0.04, tick(sd + 1, 2000.0)), Pair(0.08, noise(0.8, sd + 2, { 0.1 }, { bell(it / 0.8) * 0.8 })))
    }
    sc("fire_whoosh", "Torch swing", "Fire and steam") { sweepNoise(1.0, nx(), 300.0, 1600.0, 0.7) { bell(it / 1.0) * 2.2 } }
    sc("fire_out", "Fire put out", "Fire and steam") {
        val sd = nx()
        layer(2.5, Pair(0.0, sweepNoise(1.6, sd, 3000.0, 400.0, 0.8) { (1 - it / 1.6).coerceAtLeast(0.0) * 2.0 }), Pair(0.0, noise(2.0, sd + 1, { 0.5 }, { exp(-it * 1.5) * 0.8 }, true)))
    }
    sc("steam_hiss", "Steam hiss", "Fire and steam") { noise(3.5, nx(), { 0.55 }, { 0.8 + 0.1 * sin(it * 6.0) }, true) }
    sc("steam_vent", "Steam venting", "Fire and steam") {
        noise(3.0, nx(), { 0.5 }, { (1 - exp(-it * 12.0)) * exp(-it * 0.9) * 1.6 }, true)
    }
    sc("steam_kettle", "Kettle whistling", "Fire and steam") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.5 }, { 0.5 * (1 - exp(-it * 2.0)) }, true)), Pair(0.0, tone(4.0, { 2300.0 + 500.0 * (1 - exp(-it * 1.5)) }, { (1 - exp(-it * 3.0)) * 0.5 }, 0.2)))
    }
    sc("steam_geyser", "Geyser", "Fire and steam") { layer(5.0, Pair(0.0, swell(5.0, nx(), 0.45, 0.4).g(1.2)), Pair(0.0, noise(5.0, nx(), { 0.04 }, { bell(it / 5.0) * 2.0 }))) }
    sc("steam_pipe", "Leaking steam pipe", "Fire and steam") {
        val sd = nx()
        layer(4.0, Pair(0.0, noise(4.0, sd, { 0.55 }, { 0.8 }, true)), Pair(0.0, resNoise(4.0, sd + 1, 3500.0, 8.0) { 0.8 }))
    }
    sc("lava_rumble", "Volcano rumble", "Fire and steam") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.012 }, { 3.5 + sin(it * 3.0) })), Pair(0.0, tone(6.0, { 38.0 + 4.0 * sin(it * 1.3) }, { 0.7 })), Pair(0.0, rocks(6.0, sd + 1, 10, 0.2, 1.0)))
    }
    sc("lava_bubble", "Lava bubbling", "Fire and steam") {
        val sd = nx()
        layer(5.0, Pair(0.0, dripping(sd, 5.0, 0.35, 70.0, 180.0, true)), Pair(0.0, noise(5.0, sd + 1, { 0.02 }, { 1.2 })), Pair(0.0, crackles(5.0, sd + 2, 6.0, 0.4, 90.0, 0.5)))
    }
    sc("smoke_hiss", "Smoke hiss", "Fire and steam") { noise(3.5, nx(), { 0.35 }, { 0.6 }, true) }
    sc("fire_sizzle", "Sizzling", "Fire and steam") {
        val sd = nx()
        layer(3.5, Pair(0.0, crackles(3.5, sd, 160.0, 0.7, 250.0, 1.0)), Pair(0.0, noise(3.5, sd + 1, { 0.6 }, { 0.5 }, true)))
    }
    sc("fire_frying", "Frying pan", "Fire and steam") {
        val sd = nx()
        layer(4.0, Pair(0.0, crackles(4.0, sd, 90.0, 0.6, 200.0, 1.2)), Pair(0.0, noise(4.0, sd + 1, { 0.5 }, { 0.4 }, true)), Pair(0.0, resNoise(4.0, sd + 2, 1800.0, 2.0) { 0.4 }))
    }

    // ---------------------------------------------------------------- EARTH AND ROCKS (20)
    sc("rock_fall", "Rockfall", "Earth and rocks") { rocks(3.5, nx(), 24, 0.35, 1.4) }
    sc("rock_pebbles", "Falling pebbles", "Earth and rocks") { rocks(3.0, nx(), 30, 0.6, 0.9) }
    sc("rock_tumble", "Rocks tumbling", "Earth and rocks") {
        val sd = nx()
        layer(4.0, Pair(0.0, rocks(4.0, sd, 36, 0.3, 1.4)), Pair(0.0, noise(4.0, sd + 1, { 0.03 }, { bell(it / 4.0) * 2.0 })))
    }
    sc("rock_slide", "Landslide", "Earth and rocks") {
        val sd = nx()
        layer(6.0, Pair(0.0, swell(6.0, sd, 0.05, 0.35).g(1.5)), Pair(0.0, rocks(6.0, sd + 1, 50, 0.3, 1.3)))
    }
    sc("rock_avalanche", "Avalanche", "Earth and rocks") {
        val sd = nx()
        layer(8.0, Pair(0.0, swell(8.0, sd, 0.08, 0.3).g(1.6)), Pair(0.0, noise(8.0, sd + 1, { 0.4 }, { bell(it / 8.0) * 0.5 }, true)), Pair(0.0, rocks(8.0, sd + 2, 30, 0.25, 1.0)))
    }
    sc("quake", "Earthquake", "Earth and rocks") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.012 }, { (1.0 + 0.5 * sin(it * 50.0)) * (0.4 + 0.6 * bell(it / 6.0)) * 3.5 })), Pair(0.0, tone(6.0, { 32.0 + 5.0 * sin(it * 2.0) }, { bell(it / 6.0) })), Pair(0.0, rocks(6.0, sd + 1, 14, 0.25, 1.0)))
    }
    sc("tremor", "Small tremor", "Earth and rocks") { layer(4.0, Pair(0.0, noise(4.0, nx(), { 0.012 }, { (1.0 + 0.5 * sin(it * 40.0)) * bell(it / 4.0) * 2.5 })), Pair(0.0, tone(4.0, { 45.0 }, { bell(it / 4.0) * 0.6 }))) }
    sc("gravel_pour", "Pouring gravel", "Earth and rocks") {
        val sd = nx()
        layer(3.5, Pair(0.0, crackles(3.5, sd, 120.0, 0.6, 160.0, 1.2)), Pair(0.0, noise(3.5, sd + 1, { 0.5 }, { bell(it / 3.5) * 0.6 }, true)))
    }
    sc("sand_pour", "Pouring sand", "Earth and rocks") { noise(3.5, nx(), { 0.7 }, { bell(it / 3.5) * 0.7 }, true) }
    sc("sand_wind", "Sand blowing", "Earth and rocks") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.7 }, { (0.5 + 0.5 * sin(it * 1.2)) * 0.7 }, true)), Pair(0.0, noise(5.0, sd + 1, { 0.05 }, { (0.5 + 0.5 * sin(it * 1.2)) * 2.0 })))
    }
    sc("dust_storm", "Dust storm", "Earth and rocks") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(6.0, sd, { 0.1 + 0.06 * sin(it * 1.8) }, { (0.6 + 0.4 * sin(it * 1.4)) * 4.0 })), Pair(0.0, noise(6.0, sd + 1, { 0.7 }, { 0.5 }, true)))
    }
    sc("dirt_crumble", "Dirt crumbling", "Earth and rocks") {
        val sd = nx()
        layer(3.0, Pair(0.0, rocks(3.0, sd, 14, 0.5, 0.8)), Pair(0.0, noise(3.0, sd + 1, { 0.2 }, { exp(-it * 1.3) * 0.8 })))
    }
    sc("cave_in", "Cave-in", "Earth and rocks") {
        val sd = nx()
        layer(6.0, Pair(0.0, noise(5.0, sd, { 0.04 }, { hit(it, 1.1) * 4.0 })), Pair(0.0, rocks(6.0, sd + 1, 40, 0.3, 1.4)), Pair(0.0, tone(3.0, { 45.0 }, { hit(it, 1.2) })))
    }
    sc("boulder_roll", "Boulder rolling", "Earth and rocks") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.03 + 0.02 * sin(it * 9.0) }, { bell(it / 5.0) * (1.5 + sin(it * 9.0)) * 2.0 })), Pair(0.0, rocks(5.0, sd + 1, 12, 0.2, 1.0)))
    }
    sc("stone_scrape", "Stone scraping", "Earth and rocks") {
        val sd = nx()
        layer(2.5, Pair(0.0, noise(2.5, sd, { 0.2 }, { bell(it / 2.5) * 1.2 })), Pair(0.0, resNoise(2.5, sd + 1, 160.0, 5.0) { bell(it / 2.5) * 1.5 }))
    }
    sc("stone_door", "Heavy stone door", "Earth and rocks") {
        val sd = nx()
        layer(4.5, Pair(0.0, noise(4.0, sd, { 0.08 }, { bell(it / 4.0) * 2.5 })), Pair(0.0, tone(4.0, { 60.0 + 10.0 * sin(it * 3.0) }, { bell(it / 4.0) * 0.8 }, 0.5)), Pair(3.9, thud(50.0, sd + 1)))
    }
    sc("wall_crumble", "Crumbling wall", "Earth and rocks") {
        val sd = nx()
        layer(4.0, Pair(0.0, rocks(4.0, sd, 28, 0.4, 1.1)), Pair(0.0, noise(4.0, sd + 1, { 0.07 }, { exp(-it * 0.9) * 1.4 })))
    }
    sc("digging", "Digging", "Earth and rocks") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 5) {
            parts.add(Pair(c * 0.8, noise(0.3, sd + c, { 0.5 }, { hit(it, 12.0) * 1.2 }, true)))
            parts.add(Pair(c * 0.8 + 0.35, noise(0.3, sd + 10 + c, { 0.08 }, { bell(it / 0.3) * 1.4 })))
        }
        layer(4.5, *parts.toTypedArray())
    }
    sc("mud", "Squelching mud", "Earth and rocks") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 5) parts.add(Pair(c * 0.55, tone(0.3, { 220.0 - 150.0 * it / 0.3 }, { bell(it / 0.3) * 0.8 }, 0.5).g(0.9)))
        layer(3.2, Pair(0.0, layer(3.2, *parts.toTypedArray())), Pair(0.0, noise(3.2, sd, { 0.2 }, { 0.3 }, true)))
    }
    sc("ground_crack", "Ground cracking", "Earth and rocks") {
        val sd = nx()
        layer(3.0, Pair(0.0, crackles(2.5, sd, 18.0, 0.4, 70.0, 1.4)), Pair(0.0, noise(3.0, sd + 1, { 0.03 }, { bell(it / 3.0) * 2.0 })))
    }

    // ---------------------------------------------------------------- BIRDS AND INSECTS (24)
    sc("bird_sparrows", "Sparrows", "Birds and insects") { chirps(4.0, nx(), 16, 3500.0, 5000.0, 0.06, 80.0) }
    sc("bird_robin", "Robin song", "Birds and insects") { chirps(4.0, nx(), 6, 2500.0, 4000.0, 0.14, 25.0) }
    sc("bird_chorus", "Dawn chorus", "Birds and insects") { chirps(6.0, nx(), 36, 2200.0, 5500.0, 0.09, 50.0) }
    sc("bird_song", "Songbird", "Birds and insects") { chirps(5.0, nx(), 5, 2800.0, 4200.0, 0.18, 18.0) }
    sc("bird_canary", "Canary trill", "Birds and insects") { chirps(4.0, nx(), 8, 4000.0, 6000.0, 0.1, 140.0) }
    sc("bird_finch", "Finches", "Birds and insects") { chirps(4.0, nx(), 12, 3200.0, 5200.0, 0.07, 100.0) }
    sc("bird_swallow", "Swallows", "Birds and insects") { chirps(4.0, nx(), 10, 4500.0, 6500.0, 0.08, 120.0) }
    sc("bird_nightingale", "Nightingale", "Birds and insects") { chirps(6.0, nx(), 10, 2000.0, 3600.0, 0.2, 35.0) }
    sc("bird_woodpecker", "Woodpecker", "Birds and insects") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (b in 0 until 3) for (c in 0 until 9) parts.add(Pair(b * 1.2 + c * 0.065, resNoise(0.05, sd + b * 20 + c, 1500.0, 3.0) { hit(it, 100.0) * 2.5 }))
        layer(4.0, *parts.toTypedArray())
    }
    sc("bird_cuckoo", "Cuckoo", "Birds and insects") {
        val a = tone(0.3, { 760.0 }, { bell(it / 0.3) * 0.7 }, 0.2)
        val b = tone(0.4, { 600.0 }, { bell(it / 0.4) * 0.7 }, 0.2)
        layer(4.0, Pair(0.0, a), Pair(0.35, b), Pair(2.0, a), Pair(2.35, b))
    }
    sc("bird_dove", "Dove cooing", "Birds and insects") {
        val coo = { f: Double -> tone(0.45, { f + 20.0 * sin(it * 12.0) }, { bell(it / 0.45) * 0.6 }, 0.3) }
        layer(4.0, Pair(0.0, coo(420.0)), Pair(0.55, coo(470.0)), Pair(1.1, coo(420.0)), Pair(2.2, coo(420.0)), Pair(2.75, coo(470.0)))
    }
    sc("bird_owl_hoots", "Owl hooting", "Birds and insects") {
        val h = tone(0.5, { 400.0 - 40.0 * it }, { bell(it / 0.5) * 0.8 }, 0.4)
        layer(5.0, Pair(0.0, h), Pair(0.7, h), Pair(1.4, h.g(0.9)), Pair(3.0, h), Pair(3.7, h))
    }
    sc("bird_crow", "Crow caw (approx)", "Birds and insects") {
        val sd = nx()
        val caw = layer(0.5, Pair(0.0, tone(0.4, { 560.0 - 160.0 * it / 0.4 }, { bell(it / 0.4) * 0.8 }, 0.9, 0.7)), Pair(0.0, noise(0.4, sd, { 0.2 }, { bell(it / 0.4) * 0.5 })))
        layer(4.0, Pair(0.0, caw), Pair(0.6, caw.g(0.9)), Pair(2.2, caw), Pair(2.8, caw.g(0.8)), Pair(3.4, caw.g(0.7)))
    }
    sc("bird_gull", "Seagulls (approx)", "Birds and insects") {
        val gull = tone(0.7, { 1000.0 + 500.0 * sin(PI * it / 0.7) - 200.0 * it }, { bell(it / 0.7) * 0.7 }, 0.6, 0.3)
        layer(5.0, Pair(0.0, gull), Pair(1.2, gull.g(0.8)), Pair(2.9, gull.g(0.9)), Pair(3.6, gull.g(0.6)))
    }
    sc("bird_eagle", "Eagle screech (approx)", "Birds and insects") {
        layer(2.5, Pair(0.0, tone(1.4, { 2600.0 - 800.0 * it + 100.0 * sin(it * 40.0) }, { hit(it, 2.0) * 0.8 }, 0.5, 0.3)), Pair(0.0, noise(1.2, nx(), { 0.3 }, { hit(it, 3.0) * 0.3 }, true)))
    }
    sc("bird_rooster", "Rooster (approx)", "Birds and insects") {
        layer(3.0, Pair(0.0, tone(0.3, { 500.0 + 300.0 * it / 0.3 }, { bell(it / 0.3) * 0.7 }, 0.8, 0.5)), Pair(0.35, tone(0.3, { 700.0 + 200.0 * it / 0.3 }, { bell(it / 0.3) * 0.7 }, 0.8, 0.5)), Pair(0.7, tone(1.1, { 1100.0 - 600.0 * it / 1.1 + 40.0 * sin(it * 30.0) }, { bell(it / 1.1) * 0.8 }, 0.8, 0.5)))
    }
    sc("bird_duck", "Ducks (approx)", "Birds and insects") {
        val q = tone(0.18, { 420.0 - 100.0 * it / 0.18 }, { bell(it / 0.18) * 0.8 }, 0.9, 0.7)
        layer(4.0, Pair(0.0, q), Pair(0.25, q.g(0.8)), Pair(0.5, q.g(0.7)), Pair(2.0, q), Pair(2.25, q.g(0.8)))
    }
    sc("bird_pigeons", "Pigeons", "Birds and insects") {
        val sd = nx()
        layer(4.0, Pair(0.0, chirps(4.0, sd, 5, 400.0, 560.0, 0.3, 14.0).g(1.5)), Pair(0.0, noise(4.0, sd + 1, { 0.03 }, { 0.2 })))
    }
    sc("bug_cicadas", "Cicadas", "Birds and insects") { tone(4.0, { 5200.0 + 200.0 * sin(it * 2.0) }, { (0.5 + 0.5 * sin(it * 90.0)) * (0.6 + 0.4 * sin(it * 1.5)) * 0.5 }) }
    sc("bug_crickets_many", "Cricket chorus", "Birds and insects") {
        layer(5.0, Pair(0.0, gate(5.0, 4200.0, 26.0)), Pair(0.0, gate(5.0, 4600.0, 30.0).g(0.8)), Pair(0.0, gate(5.0, 3900.0, 22.0).g(0.7)))
    }
    sc("bug_bees", "Buzzing bees", "Birds and insects") { tone(4.0, { 190.0 + 15.0 * sin(it * 3.0) + 8.0 * sin(it * 41.0) }, { 0.4 + 0.2 * sin(it * 2.0) }, 0.8, 0.6) }
    sc("bug_fly", "Fly buzzing", "Birds and insects") { tone(4.0, { 160.0 + 60.0 * sin(it * 7.0) + 40.0 * sin(it * 13.0) }, { (0.3 + 0.3 * sin(it * 1.1)).coerceAtLeast(0.0) + 0.05 }, 0.9, 0.7) }
    sc("bug_mosquito", "Mosquito whine", "Birds and insects") { tone(4.0, { 620.0 + 40.0 * sin(it * 4.0) + 20.0 * sin(it * 11.0) }, { 0.2 + 0.2 * sin(it * 0.9) }, 0.3) }
    sc("bug_grasshopper", "Grasshoppers", "Birds and insects") { gate(4.0, 5800.0, 40.0) }
    sc("bug_locusts", "Locust swarm", "Birds and insects") {
        val sd = nx()
        layer(5.0, Pair(0.0, noise(5.0, sd, { 0.15 }, { 1.0 + 0.3 * sin(it * 60.0) }, true)), Pair(0.0, tone(5.0, { 230.0 }, { 0.2 }, 0.8, 0.6)))
    }

    // ---------------------------------------------------------------- ANIMALS (approx) (10)
    sc("an_frogs", "Frogs (approx)", "Animals (approx)") { frogs(5.0, nx(), 9, 320.0) }
    sc("an_toads", "Toads (approx)", "Animals (approx)") { frogs(5.0, nx(), 5, 140.0) }
    sc("an_bats", "Bats squeaking", "Animals (approx)") { chirps(4.0, nx(), 10, 6500.0, 8500.0, 0.05, 200.0).g(0.8) }
    sc("an_snake", "Snake hiss", "Animals (approx)") { noise(2.5, nx(), { 0.6 }, { (1 - exp(-it * 6.0)) * exp(-it * 0.8) * 1.2 }, true) }
    sc("an_purr", "Cat purring", "Animals (approx)") { tone(4.0, { 26.0 }, { (0.6 + 0.4 * sin(it * 1.2)) }, 0.9, 0.8) }
    sc("an_gallop", "Horse galloping", "Animals (approx)") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 6) {
            val base = c * 0.5
            parts.add(Pair(base, footstep(sd + c, 0, 0.7)))
            parts.add(Pair(base + 0.11, footstep(sd + 50 + c, 0, 0.8).g(0.8)))
            parts.add(Pair(base + 0.22, footstep(sd + 90 + c, 0, 0.75).g(0.9)))
        }
        layer(3.5, *parts.toTypedArray())
    }
    sc("an_trot", "Horse trotting", "Animals (approx)") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 10) parts.add(Pair(c * 0.3, footstep(sd + c, 0, 0.75)))
        layer(3.5, *parts.toTypedArray())
    }
    sc("an_neigh", "Horse neigh (approx)", "Animals (approx)") {
        tone(1.4, { 700.0 + 500.0 * sin(PI * it / 1.4) + 60.0 * sin(it * 35.0) - 100.0 * it }, { bell(it / 1.4) * 0.8 }, 0.7, 0.5)
    }
    sc("an_lion", "Lion roar (approx)", "Animals (approx)") {
        val sd = nx()
        layer(3.0, Pair(0.0, tone(2.5, { 95.0 - 20.0 * it + 8.0 * sin(it * 25.0) }, { bell(it / 2.5) * 0.9 }, 0.9, 0.8)), Pair(0.0, noise(2.5, sd, { 0.08 }, { bell(it / 2.5) * 1.6 })))
    }
    sc("an_cattle", "Cow moo (approx)", "Animals (approx)") {
        tone(1.8, { 130.0 + 40.0 * sin(PI * it / 1.8) }, { bell(it / 1.8) * 0.8 }, 0.9, 0.6)
    }

    // ---------------------------------------------------------------- FOOTSTEPS (28)
    class Wk(val id: String, val label: String, val steps: Int, val pace: Double, val surface: Int, val tail: Double)
    val walks = listOf(
        Wk("hard_slow", "Slow steps on hard floor", 6, 0.8, 0, 0.0),
        Wk("hard", "Walking on hard floor", 8, 0.55, 0, 0.0),
        Wk("hard_fast", "Brisk steps on hard floor", 10, 0.4, 0, 0.0),
        Wk("hard_run", "Running on hard floor", 12, 0.26, 0, 0.0),
        Wk("gravel_slow", "Slow steps on gravel", 6, 0.8, 1, 0.0),
        Wk("gravel", "Walking on gravel", 8, 0.55, 1, 0.0),
        Wk("gravel_run", "Running on gravel", 12, 0.27, 1, 0.0),
        Wk("wood_slow", "Slow steps on wood", 6, 0.8, 2, 0.0),
        Wk("wood", "Walking on wooden floor", 8, 0.55, 2, 0.0),
        Wk("wood_run", "Running on wooden floor", 12, 0.27, 2, 0.0),
        Wk("grass_slow", "Slow steps on grass", 6, 0.8, 3, 0.0),
        Wk("grass", "Walking on grass", 8, 0.55, 3, 0.0),
        Wk("grass_run", "Running on grass", 12, 0.27, 3, 0.0),
        Wk("hall", "Steps in a long hallway", 7, 0.6, 0, 0.7),
        Wk("hall_run", "Running in a hallway", 10, 0.3, 0, 0.7),
        Wk("cave_walk", "Steps in a cave", 7, 0.65, 1, 1.0),
        Wk("church", "Steps in a big hall", 6, 0.75, 0, 1.4),
        Wk("wood_hall", "Steps in an old house", 7, 0.65, 2, 0.5)
    )
    for (w in walks) {
        val sd = nx()
        sc("step_${w.id}", w.label, "Footsteps") {
            val m = walk(w.steps, w.pace, w.surface, sd)
            if (w.tail > 0.0) echoes(m, w.tail, Pair(0.13, 0.4), Pair(0.27, 0.25), Pair(0.45, 0.14), Pair(0.7, 0.08)) else m
        }
    }
    sc("step_sneak", "Sneaking", "Footsteps") { walk(6, 0.95, 3, nx()).g(0.6) }
    sc("step_sneak_hard", "Sneaking on hard floor", "Footsteps") { walk(6, 0.95, 0, nx()).g(0.5) }
    sc("step_limp", "Limping", "Footsteps") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 5) {
            parts.add(Pair(c * 1.0, footstep(sd + c, 0, 1.0)))
            parts.add(Pair(c * 1.0 + 0.55, footstep(sd + 40 + c, 0, 0.8).g(0.55)))
        }
        layer(5.6, *parts.toTypedArray())
    }
    sc("step_march", "Soldiers marching", "Footsteps") {
        val sd = nx()
        layer(5.0, Pair(0.0, walk(8, 0.55, 0, sd)), Pair(0.01, walk(8, 0.55, 0, sd + 3).g(0.8)), Pair(0.02, walk(8, 0.55, 0, sd + 6).g(0.8)), Pair(0.015, walk(8, 0.55, 0, sd + 9).g(0.7)))
    }
    sc("step_crowd_run", "Many people running", "Footsteps") {
        val sd = nx()
        layer(4.0, Pair(0.0, walk(12, 0.28, 0, sd)), Pair(0.03, walk(12, 0.26, 0, sd + 3).g(0.8)), Pair(0.06, walk(12, 0.3, 2, sd + 6).g(0.8)), Pair(0.09, walk(12, 0.27, 0, sd + 9).g(0.7)))
    }
    sc("step_stairs", "Climbing stairs", "Footsteps") { walk(9, 0.45, 2, nx()) }
    sc("step_single", "One footstep", "Footsteps") { footstep(nx(), 0, 1.0) }
    sc("step_single_wood", "One footstep on wood", "Footsteps") { footstep(nx(), 2, 1.0) }
    sc("step_single_gravel", "One footstep on gravel", "Footsteps") { footstep(nx(), 1, 1.0) }
    sc("step_single_grass", "One footstep on grass", "Footsteps") { footstep(nx(), 3, 1.0) }
    sc("step_approach", "Steps coming closer", "Footsteps") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 8) parts.add(Pair(c * 0.6, footstep(sd + c, 0, 1.0).g(0.2 + 0.8 * c / 7.0)))
        layer(5.4, *parts.toTypedArray())
    }
    sc("step_leave", "Steps going away", "Footsteps") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 8) parts.add(Pair(c * 0.6, footstep(sd + c, 0, 1.0).g(1.0 - 0.85 * c / 7.0)))
        layer(5.4, *parts.toTypedArray())
    }

    // ---------------------------------------------------------------- DOORS AND OBJECTS (36)
    sc("door_creak_slow", "Slow door creak", "Doors and objects") { creak(2.6, 260.0, 26.0) }
    sc("door_creak_short", "Short door creak", "Doors and objects") { creak(0.9, 340.0, 32.0) }
    sc("door_creak_high", "High squeaky hinge", "Doors and objects") { creak(1.4, 720.0, 40.0) }
    sc("door_creak_low", "Deep old door creak", "Doors and objects") { creak(2.2, 150.0, 22.0) }
    sc("door_open", "Door opening", "Doors and objects") {
        val sd = nx()
        layer(2.2, Pair(0.0, tick(sd, 1800.0)), Pair(0.05, tick(sd + 1, 1200.0)), Pair(0.15, creak(1.6, 300.0, 28.0)))
    }
    sc("door_close", "Door closing", "Doors and objects") { layer(1.2, Pair(0.0, creak(0.5, 320.0, 30.0)), Pair(0.45, thud(110.0, nx())), Pair(0.5, tick(nx(), 1500.0))) }
    sc("door_slam", "Door slam", "Doors and objects") { echoes(thud(85.0, nx()).g(1.4), 0.8, Pair(0.14, 0.3), Pair(0.3, 0.15)) }
    sc("door_wood_knock", "Knocking on wood", "Doors and objects") {
        val sd = nx()
        layer(2.0, Pair(0.0, resNoise(0.2, sd, 420.0, 7.0) { hit(it, 25.0) * 3.0 }), Pair(0.3, resNoise(0.2, sd + 1, 430.0, 7.0) { hit(it, 25.0) * 3.0 }), Pair(0.6, resNoise(0.2, sd + 2, 410.0, 7.0) { hit(it, 25.0) * 3.0 }))
    }
    sc("door_knock_fast", "Fast knocking", "Doors and objects") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 6) parts.add(Pair(c * 0.14, resNoise(0.2, sd + c, 400.0 + c * 6.0, 7.0) { hit(it, 25.0) * 3.0 }))
        layer(1.5, *parts.toTypedArray())
    }
    sc("door_metal", "Metal door clang", "Doors and objects") { layer(2.0, Pair(0.0, bellTone(260.0, 1.8, 3.0, doubleArrayOf(1.0, 1.59, 2.14, 2.65, 3.5))), Pair(0.0, thud(90.0, nx()))) }
    sc("door_metal_knock", "Knock on metal", "Doors and objects") {
        val k = bellTone(600.0, 0.5, 9.0, doubleArrayOf(1.0, 1.59, 2.14))
        layer(2.0, Pair(0.0, k), Pair(0.35, k.g(0.9)), Pair(0.7, k.g(0.8)))
    }
    sc("gate_creak", "Gate creaking", "Doors and objects") { creak(2.0, 520.0, 36.0) }
    sc("gate_heavy", "Heavy gate opening", "Doors and objects") {
        val sd = nx()
        layer(4.0, Pair(0.0, creak(3.5, 90.0, 18.0)), Pair(0.0, noise(3.5, sd, { 0.06 }, { bell(it / 3.5) * 1.8 })), Pair(3.4, thud(60.0, sd + 1)))
    }
    sc("gate_clang", "Iron gate clang", "Doors and objects") { layer(2.5, Pair(0.0, bellTone(180.0, 2.3, 2.5, doubleArrayOf(1.0, 1.5, 2.1, 2.9, 3.7))), Pair(0.0, thud(70.0, nx()))) }
    sc("window_open", "Window opening", "Doors and objects") { sweepNoise(0.9, nx(), 500.0, 1400.0, 1.0) { bell(it / 0.9) * 1.6 } }
    sc("window_shut", "Window shutting", "Doors and objects") { layer(1.2, Pair(0.0, sweepNoise(0.7, nx(), 1400.0, 500.0, 1.0) { bell(it / 0.7) * 1.4 }), Pair(0.7, thud(160.0, nx()))) }
    sc("lock_click", "Lock clicking", "Doors and objects") { layer(0.6, Pair(0.0, tick(nx(), 2200.0)), Pair(0.12, tick(nx(), 1500.0))) }
    sc("lock_key", "Key turning in a lock", "Doors and objects") { ticks(6, 0.09, nx(), 2000.0) }
    sc("keys_jingle", "Keys jingling", "Doors and objects") {
        val r = java.util.Random(nx())
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 12) parts.add(Pair(r.nextDouble() * 0.9, bellTone(2800.0 + r.nextDouble() * 2200.0, 0.3, 14.0, doubleArrayOf(1.0, 2.3, 3.7)).g(0.5)))
        layer(1.4, *parts.toTypedArray())
    }
    sc("chest_open", "Chest opening", "Doors and objects") { layer(2.0, Pair(0.0, tick(nx(), 1700.0)), Pair(0.1, creak(1.2, 380.0, 30.0)), Pair(1.2, thud(130.0, nx()).g(0.6))) }
    sc("latch", "Latch clicking", "Doors and objects") { layer(0.5, Pair(0.0, tick(nx(), 2500.0)), Pair(0.06, tick(nx(), 1700.0))) }
    sc("drawer", "Drawer sliding", "Doors and objects") { layer(1.6, Pair(0.0, sweepNoise(1.0, nx(), 400.0, 900.0, 1.0) { bell(it / 1.0) * 1.3 }), Pair(1.0, thud(180.0, nx()).g(0.4))) }
    sc("paper_rustle", "Paper rustling", "Doors and objects") {
        val sd = nx()
        layer(2.5, Pair(0.0, crackles(2.5, sd, 70.0, 0.7, 150.0, 0.8)), Pair(0.0, noise(2.5, sd + 1, { 0.5 }, { 0.3 + 0.2 * sin(it * 6.0) }, true)))
    }
    sc("page_turn", "Page turning", "Doors and objects") { layer(1.0, Pair(0.0, sweepNoise(0.5, nx(), 1800.0, 700.0, 0.8) { bell(it / 0.5) * 1.4 }), Pair(0.45, tick(nx(), 1200.0).g(0.3))) }
    sc("cloth", "Cloth rustling", "Doors and objects") { noise(2.5, nx(), { 0.3 }, { (0.2 + 0.3 * bell((it % 1.0) / 1.0)) * 1.4 }, true) }
    sc("rope_creak", "Rope creaking", "Doors and objects") { creak(1.8, 500.0, 60.0) }
    sc("glass_clink", "Glass clink", "Doors and objects") { bellTone(2600.0, 0.8, 7.0, doubleArrayOf(1.0, 2.4, 4.1)) }
    sc("glass_cheers", "Glasses clinking", "Doors and objects") {
        layer(1.5, Pair(0.0, bellTone(2500.0, 0.8, 7.0, doubleArrayOf(1.0, 2.4, 4.1))), Pair(0.03, bellTone(3100.0, 0.7, 8.0, doubleArrayOf(1.0, 2.4, 4.1)).g(0.8)))
    }
    sc("bottle_clink", "Bottle clink", "Doors and objects") { bellTone(1700.0, 0.7, 9.0, doubleArrayOf(1.0, 2.3, 3.8)) }
    sc("coin_drop", "Coin dropping", "Doors and objects") {
        layer(1.8, Pair(0.0, bellTone(3300.0, 0.5, 10.0, doubleArrayOf(1.0, 2.5))), Pair(0.18, bellTone(3300.0, 0.4, 10.0, doubleArrayOf(1.0, 2.5)).g(0.6)), Pair(0.3, bellTone(3300.0, 0.3, 10.0, doubleArrayOf(1.0, 2.5)).g(0.35)))
    }
    sc("plate_down", "Plate set down", "Doors and objects") { layer(1.0, Pair(0.0, bellTone(1900.0, 0.6, 10.0, doubleArrayOf(1.0, 2.1, 3.3)).g(0.5)), Pair(0.0, thud(250.0, nx()).g(0.5))) }
    sc("switch", "Switch flicking", "Doors and objects") { layer(0.4, Pair(0.0, tick(nx(), 2800.0)), Pair(0.0, thud(300.0, nx()).g(0.2))) }
    sc("button", "Button click", "Doors and objects") { tick(nx(), 3200.0) }
    sc("zipper", "Zipper", "Doors and objects") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 30) parts.add(Pair(c * 0.014, tick(sd + c, 2000.0 + c * 50.0)))
        layer(0.7, *parts.toTypedArray())
    }
    sc("clock_tick", "Ticking clock", "Doors and objects") { ticks(10, 0.5, nx(), 1800.0) }
    sc("wood_creak", "Creaking floorboard", "Doors and objects") { creak(1.0, 200.0, 34.0) }
    sc("hammer", "Hammering", "Doors and objects") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 5) {
            parts.add(Pair(c * 0.55, resNoise(0.12, sd + c, 1500.0, 3.0) { hit(it, 55.0) * 3.0 }))
            parts.add(Pair(c * 0.55, bellTone(1200.0, 0.35, 12.0, doubleArrayOf(1.0, 2.76)).g(0.4)))
        }
        layer(3.0, *parts.toTypedArray())
    }
    sc("wood_chop", "Chopping wood", "Doors and objects") {
        val sd = nx()
        val parts = ArrayList<Pair<Double, FloatArray>>()
        for (c in 0 until 4) {
            parts.add(Pair(c * 0.9, resNoise(0.15, sd + c, 260.0, 2.0) { hit(it, 28.0) * 3.5 }))
            parts.add(Pair(c * 0.9, noise(0.06, sd + 10 + c, { 0.5 }, { hit(it, 70.0) * 1.2 }, true)))
        }
        layer(3.8, *parts.toTypedArray())
    }
    sc("saw", "Sawing wood", "Doors and objects") {
        layer(3.0, Pair(0.0, noise(3.0, nx(), { 0.3 }, { (0.5 + 0.5 * sin(it * 12.0)).coerceAtLeast(0.0) * 0.9 }, true)), Pair(0.0, tone(3.0, { 380.0 + 20.0 * sin(it * 12.0) }, { 0.1 })))
    }
    sc("bucket", "Bucket clanking", "Doors and objects") { layer(1.5, Pair(0.0, bellTone(700.0, 0.9, 7.0, doubleArrayOf(1.0, 1.7, 2.3, 3.3))), Pair(0.0, thud(180.0, nx()).g(0.4))) }
}
