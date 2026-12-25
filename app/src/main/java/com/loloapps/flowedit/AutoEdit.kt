package com.loloapps.flowedit

import com.loloapps.flowedit.render.BuiltinSounds

/**
 * Auto-edit: puts effects and scene sounds where they belong.
 * 1) The edit plan from the user's chatbot ("18 | effect: Rain | sound: Rain on roof").
 * 2) Optional keyword helper that fills scenes the plan left empty.
 * The plan only gives names; the app finds the closest effect and sound it has.
 */
object AutoEdit {
    class Plan(val effects: List<String>, val sounds: List<String>, val stickers: List<String> = emptyList())
    class Result(val scenes: Int, val effects: Int, val sounds: Int, val notFound: List<String>, val fromPlan: Int, val fromKeywords: Int, val stickers: Int = 0)

    private val none = setOf("none", "-", "—", "n/a", "na", "nothing", "no")
    private val lineRe = Regex("""^(?:scene\s*)?(\d{1,5})\s*[:|.\-)]\s*(.*)$""", RegexOption.IGNORE_CASE)

    /** Scene number (1 based, as shown in the app) -> what to add. */
    fun parse(text: String): Map<Int, Plan> {
        val eff = HashMap<Int, MutableList<String>>()
        val snd = HashMap<Int, MutableList<String>>()
        val stk = HashMap<Int, MutableList<String>>()
        val seen = LinkedHashSet<Int>()
        for (raw in text.lines()) {
            val line = raw.trim().trimStart('-', '*', '•', ' ').replace("`", "")
            val m = lineRe.find(line) ?: continue
            val n = m.groupValues[1].toIntOrNull() ?: continue
            if (n < 1) continue
            for (part in m.groupValues[2].split("|")) {
                val kv = part.split(":", limit = 2)
                if (kv.size < 2) continue
                val key = kv[0].trim().lowercase()
                val vals = kv[1].split(";").map { it.trim().trim('"') }.filter { it.isNotEmpty() && it.lowercase() !in none }
                if (vals.isEmpty()) continue
                if (key.startsWith("effect")) { eff.getOrPut(n) { ArrayList() }.addAll(vals); seen.add(n) }
                else if (key.startsWith("sound")) { snd.getOrPut(n) { ArrayList() }.addAll(vals); seen.add(n) }
                else if (key.startsWith("sticker")) { stk.getOrPut(n) { ArrayList() }.addAll(vals); seen.add(n) }
            }
        }
        return seen.associateWith { Plan(eff[it] ?: emptyList(), snd[it] ?: emptyList(), stk[it] ?: emptyList()) }
    }

    /** The effect that best fits what was written, or null. */
    fun findEffect(q: String): EffectCatalog.Hit? {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return null
        for (ty in EffectType.values()) {
            val l = EffectCatalog.styles(ty)
            if (ty.label.lowercase() == t) return EffectCatalog.Hit(ty, 0, ty.label)
            for (i in l.indices) {
                if ((ty.label + " · " + l[i].name).lowercase() == t || l[i].name.lowercase() == t) return EffectCatalog.Hit(ty, i, ty.label + " · " + l[i].name)
            }
        }
        val base = t.substringBefore("·").trim()
        return EffectCatalog.search(t).firstOrNull() ?: EffectCatalog.search(base).firstOrNull()
    }

    /** The scene sound that best fits what was written, or null. */
    fun findSound(q: String): BuiltinSound? {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return null
        val words = t.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        if (words.isEmpty()) return null
        var best: BuiltinSound? = null
        var bestScore = 0.0
        for (s in BuiltinSounds.list) {
            if (s.kind != SoundKind.SCENE) continue
            val label = s.label.lowercase()
            val hay = label + " " + s.group.lowercase()
            var score = when {
                label == t -> 100.0
                label.contains(t) -> 50.0
                else -> 0.0
            }
            val hit = words.count { hay.contains(it) }
            if (score == 0.0) {
                if (hit * 2 < words.size) continue
                score = 10.0 * hit / words.size + words.count { label.contains(it) }
            }
            score -= label.length / 1000.0
            if (score > bestScore) { bestScore = score; best = s }
        }
        return best
    }

    /** Where a sticker goes when the plan names a place: x, y as a share of the frame. */
    private val places = mapOf(
        "top right" to (0.84f to 0.2f), "top left" to (0.16f to 0.2f), "bottom right" to (0.84f to 0.8f),
        "bottom left" to (0.16f to 0.8f), "center" to (0.5f to 0.5f), "centre" to (0.5f to 0.5f),
        "top" to (0.5f to 0.18f), "bottom" to (0.5f to 0.82f), "left" to (0.16f to 0.5f), "right" to (0.84f to 0.5f)
    )

    private fun placeOf(q: String): Pair<Float, Float>? = places[q.trim().lowercase().replace("-", " ").replace("_", " ")]

    /** The sticker that best fits what was written, or null. */
    fun findSticker(q: String): StickerArt.Def? {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return null
        val all = StickerArt.all
        all.firstOrNull { it.name.lowercase() == t }?.let { return it }
        val words = t.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        if (words.isEmpty()) return null
        var best: StickerArt.Def? = null
        var bestScore = 0.0
        for (d in all) {
            val name = d.name.lowercase()
            val hay = name + " " + d.keys.lowercase() + " " + d.cat.lowercase()
            val hit = words.count { hay.contains(it) }
            if (hit * 2 < words.size) continue
            val inName = words.count { name.contains(it) }
            var score = 10.0 * hit / words.size + 3.0 * inName
            if (name.contains(t)) score += 20.0
            score -= name.length / 1000.0
            if (score > bestScore) { bestScore = score; best = d }
        }
        return best
    }

    private class Rule(val re: Regex, val effect: String?, val sound: String?)
    private fun r(words: String, effect: String?, sound: String?) = Rule(Regex("\\b(" + words + ")\\b"), effect, sound)
    private val rules by lazy {
        listOf(
            r("rain|raining|rainy|drizzle|downpour", "rain", "rain"),
            r("storm|thunder|thunderstorm", "storm", "thunder"),
            r("lightning", "lightning", "lightning"),
            r("snow|snowing|blizzard|winter", "snow", "snow"),
            r("fog|mist|misty", "fog", "fog"),
            r("fire|fires|flame|flames|burning|burned|blaze", "fire", "fire"),
            r("smoke", "smoke", null),
            r("wind|windy|breeze|gust", "wind", "wind"),
            r("ocean|sea|waves|river|flood|flooded|flooding", "water", "water"),
            r("night|midnight", "night blue", null),
            r("heart|heartbeat|pulse|racing", "heartbeat", "heartbeat"),
            r("explosion|exploded|bomb|blast|exploding", "flash", "explosion"),
            r("gunshot|gun|shot|shots", "flash", "gun"),
            r("earthquake|tremor|collapsed|collapse|shook", "earthquake", "quake"),
            r("ghost|haunted|horror|scream|screamed|terror|nightmare", "fear edges", "horror"),
            r("alarm|siren|police|emergency", "red alert", "siren"),
            r("magic|spell|glow|glowing|mysterious", "glow", "magic"),
            r("stars|starry", "twinkling stars", null),
            r("sword|swords|battle|war|soldiers", null, "sword"),
            r("crowd|cheer|cheered|applause", null, "crowd"),
            r("door|doors", null, "door"),
            r("footsteps|walked|walking|sneaked", null, "footsteps"),
            r("camera|photo|photograph", null, "camera"),
            r("car|cars|engine|truck|vehicle", null, "engine"),
            r("birds|dawn|sunrise|morning", "flying birds", "birds"),
            r("dust|desert|sand", "dust", null),
            r("remember|remembered|memory|memories|decades|centuries|ancient", "sepia", null),
            r("shock|shocked|stunned|panic|panicked|afraid|fear|frightened", "shaky white edge", "heartbeat")
        )
    }

    fun keywordPlan(sceneText: String): Plan? {
        val t = sceneText.lowercase()
        val e = ArrayList<String>()
        val s = ArrayList<String>()
        for (rule in rules) {
            if (!rule.re.containsMatchIn(t)) continue
            if (rule.effect != null && e.isEmpty()) e.add(rule.effect)
            if (rule.sound != null && s.isEmpty()) s.add(rule.sound)
        }
        return if (e.isEmpty() && s.isEmpty()) null else Plan(e, s)
    }

    fun apply(p: Project, planText: String, usePlan: Boolean, useKeywords: Boolean, volume: Float = 0.35f, maxLen: Float = 3f): Pair<Project, Result> {
        val plan = if (usePlan) parse(planText) else emptyMap()
        val missing = ArrayList<String>()
        var effects = p.sceneEffects
        var sounds = p.sceneSounds
        var addedE = 0
        var addedS = 0
        var addedK = 0
        var pops = p.scenePops
        var fromPlan = 0
        var fromKw = 0
        val touched = HashSet<Int>()
        var uid = System.nanoTime()
        var lastEffectType: EffectType? = null
        for (sc in p.scenes) {
            val i = sc.index
            val fromUser = plan[i + 1]
            val pl: Plan?
            val isPlan = fromUser != null
            if (fromUser != null) pl = fromUser
            else if (useKeywords && (effects[i].isNullOrEmpty() && sounds[i].isNullOrEmpty())) pl = keywordPlan(sc.text)
            else pl = null
            if (pl == null) { lastEffectType = effects[i]?.lastOrNull()?.type; continue }
            var eList = effects[i] ?: emptyList()
            var sList = sounds[i] ?: emptyList()
            for (name in pl.effects) {
                val h = findEffect(name)
                if (h == null) { if (isPlan) missing.add("effect: $name"); continue }
                if (eList.any { it.type == h.type && it.style == h.style }) continue
                if (!isPlan && h.type == lastEffectType) continue
                eList = eList + Effect(id = ++uid, type = h.type, style = h.style, startSec = 0f)
                addedE++; touched.add(i)
                if (isPlan) fromPlan++ else fromKw++
            }
            for (name in pl.sounds) {
                val b = findSound(name)
                if (b == null) { if (isPlan) missing.add("sound: $name"); continue }
                if (sList.any { it.sound.source == SoundRef.PREFIX + b.id }) continue
                // short by default, and never longer than what is left of its own scene
                val room = (sc.durationMs / 1000f - 0.1f).coerceAtLeast(0.3f)
                val len = minOf(maxLen, room)
                sList = sList + SoundCue(id = ++uid, sound = SoundRef.builtin(b), atSec = 0.1f, volume = if (isPlan) volume else volume * 0.7f, durSec = len, fadeOut = minOf(0.5f, len / 2f))
                addedS++; touched.add(i)
                if (isPlan) fromPlan++ else fromKw++
            }
            if (pl.stickers.isNotEmpty()) {
                var spot: Pair<Float, Float>? = null
                for (name in pl.stickers) { val pp = placeOf(name); if (pp != null) spot = pp }
                var list = pops[i] ?: emptyList()
                var slot = 0
                val sceneSec = sc.durationMs / 1000f
                for (name in pl.stickers) {
                    if (placeOf(name) != null) continue
                    val d = findSticker(name)
                    if (d == null) { missing.add("sticker: $name"); continue }
                    if (list.any { it.kind == PopKind.ARROW && it.shape == d.id }) continue
                    val start = 0.3f
                    val dur = (sceneSec - start).coerceIn(0.5f, 3f)
                    val base = spot ?: (0.84f to 0.2f)
                    // a second sticker in the same scene sits a little lower so they do not cover each other
                    val q = Pop(
                        id = ++uid, kind = PopKind.ARROW, shape = d.id, text = "", live = d.live,
                        size = 0.2f, colour = 0xFFD42020.toInt(), x = base.first, y = (base.second + 0.2f * slot).coerceAtMost(0.9f),
                        startSec = start, durSec = dur
                    )
                    list = list + q
                    slot++; addedK++; touched.add(i); fromPlan++
                }
                if (list.isNotEmpty()) pops = pops + (i to list)
            }
            if (eList.isNotEmpty()) effects = effects + (i to eList)
            if (sList.isNotEmpty()) sounds = sounds + (i to sList)
            lastEffectType = eList.lastOrNull()?.type
        }
        for (n in plan.keys) if (n < 1 || n > p.scenes.size) missing.add("scene $n does not exist")
        val out = p.copy(sceneEffects = effects, sceneSounds = sounds, scenePops = pops)
        return out to Result(touched.size, addedE, addedS, missing.distinct(), fromPlan, fromKw, addedK)
    }
}
