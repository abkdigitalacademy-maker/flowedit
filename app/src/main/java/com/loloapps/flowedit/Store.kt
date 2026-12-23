package com.loloapps.flowedit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves the project to one small file, so nothing is lost when the app closes. */
class Store(private val ctx: Context, private val id: String = "") {
    private val dir: File get() = File(ctx.filesDir, "projects").also { it.mkdirs() }
    private val file: File get() = File(dir, "$id.json")

    fun save(p: Project) {
        try {
            val tmp = File(dir, "$id.tmp")
            tmp.writeText(toText(p))
            tmp.renameTo(file)
        } catch (e: Exception) {
        }
    }

    /** The whole project as text. Used for the autosave and for backup files. */
    fun toText(p: Project): String {
        val o = JSONObject()
        run {
            o.put("pictures", JSONArray().also { arr ->
                p.pictures.forEach { arr.put(JSONObject().put("u", it.uri).put("n", it.name).put("d", it.durationMs).put("v", it.video).put("c", it.clipMs).put("s", it.speed.toDouble()).put("r", it.reverse).put("t", it.startMs).put("a", it.aspect.toDouble()).put("m", it.mute)) }
            })
            o.put("pictureSource", p.pictureSource ?: JSONObject.NULL)
            o.put("voiceUri", p.voiceUri ?: JSONObject.NULL)
            o.put("voiceName", p.voiceName ?: JSONObject.NULL)
            o.put("srtUri", p.srtUri ?: JSONObject.NULL)
            o.put("srtName", p.srtName ?: JSONObject.NULL)
            o.put("voiceMs", p.voiceMs)
            val s = p.settings
            o.put("settings", JSONObject()
                .put("quality", s.quality.name).put("fps", s.fps).put("zoom", s.zoom.name)
                .put("trOn", s.transitionsOn).put("trDefault", s.defaultTransition.name)
                .put("trMs", s.transitionMs).put("minMs", s.minSceneMs).put("sharp", s.sharpen.toDouble()).put("rndTr", s.randomTransitions).put("seed", s.seed).put("wm", s.watermark).put("trPool", JSONArray(s.transitionPool.toList())).put("sndPool", JSONArray(s.soundPool.toList()))
                .put("shape", s.shape.name).put("shapeV2", true).put("fitBg", s.fitBackground.name).put("partSec", s.partSec).put("title", s.title).put("titleSec", s.titleSec).put("partLabel", s.showPartLabel).put("badgeCol", s.badgeColour).put("blurAmt", s.blurAmount).put("focus", s.focus).put("clipSnd", s.clipSound).put("bgCol", s.bgColour).put("bgImg", s.bgImage ?: "").put("wmCorner", s.watermarkCorner).put("sharp", s.sharpExport))
            o.put("overrides", JSONObject().also { ov -> p.sceneTransitions.forEach { (k, v) -> ov.put(k.toString(), v.name) } })
            o.put("effects", JSONObject().also { m ->
                p.sceneEffects.forEach { (k, list) -> if (list.isNotEmpty()) m.put(k.toString(), JSONArray().also { a -> list.forEach { a.put(effectToJson(it)) } }) }
            })
            o.put("pops", JSONObject().also { m ->
                p.scenePops.forEach { (k, list) -> if (list.isNotEmpty()) m.put(k.toString(), JSONArray().also { a -> list.forEach { a.put(popToJson(it)) } }) }
            })
            o.put("sceneSounds", JSONObject().also { m ->
                p.sceneSounds.forEach { (k, list) -> if (list.isNotEmpty()) m.put(k.toString(), JSONArray().also { a -> list.forEach { a.put(cueToJson(it)) } }) }
            })
            val au = p.audio
            o.put("audio", JSONObject()
                .put("boost", au.voiceBoost.toDouble()).put("mv", au.musicVolume.toDouble()).put("duck", au.duck)
                .put("rts", au.randomTransitionSound).put("tv", au.transitionVolume.toDouble()).put("pv", au.popVolume.toDouble())
                .also { a ->
                    au.music?.let { a.put("music", soundToJson(it)) }
                    au.transitionSound?.let { a.put("trs", soundToJson(it)) }
                    au.popSound?.let { a.put("pps", soundToJson(it)) }
                })
            val cp = p.captions
            o.put("captions", capLookToJson(cp.look).put("on", cp.on).put("all", cp.applyAll))
            if (p.captionOwn.isNotEmpty()) o.put("capown", JSONObject().also { m -> p.captionOwn.forEach { (k, v) -> m.put(k.toString(), capLookToJson(v)) } })
            val lg = p.logo
            o.put("logo", JSONObject().put("corner", lg.corner).put("size", lg.size.toDouble()).put("op", lg.opacity.toDouble())
                .also { a -> lg.uri?.let { a.put("uri", it) }; lg.name?.let { a.put("name", it) } })
            o.put("mode", p.mode.name)
            o.put("noteText", p.noteText)
            o.put("noteItems", JSONArray().also { a -> p.noteItems.forEach { a.put(JSONObject().put("i", it.id).put("t", it.text).put("d", it.done)) } })
            o.put("looks", JSONObject().also { m -> p.sceneLooks.forEach { (k, v) -> if (!v.isDefault) m.put(k.toString(), lookToJson(v)) } })
            o.put("masks", JSONObject().also { m -> p.sceneMasks.forEach { (k, v) -> m.put(k.toString(), maskToJson(v)) } })
            o.put("cues", JSONArray().also { arr ->
                p.cues.forEach { arr.put(JSONObject().put("s", it.startMs).put("e", it.endMs).put("t", it.text)) }
            })
        }
        return o.toString()
    }

    fun load(): Project? = if (file.exists()) fromText(file.readText()) else null

    /** Builds a project from text made by [toText]. Null if the text is not a project. */
    fun fromText(text: String): Project? {
        return try {
            val o = JSONObject(text)
            val pics = o.getJSONArray("pictures")
            val cues = o.getJSONArray("cues")
            Project(
                pictures = (0 until pics.length()).map { pics.getJSONObject(it).let { j -> Picture(j.getString("u"), j.getString("n"), j.optLong("d", 3000L), j.optBoolean("v", false), j.optLong("c", 0L), j.optDouble("s", 1.0).toFloat(), j.optBoolean("r", false), j.optLong("t", 0L), j.optDouble("a", 0.0).toFloat(), j.optBoolean("m", false)) } },
                pictureSource = if (o.isNull("pictureSource")) null else o.getString("pictureSource"),
                voiceUri = if (o.isNull("voiceUri")) null else o.getString("voiceUri"),
                voiceName = if (o.isNull("voiceName")) null else o.getString("voiceName"),
                srtUri = if (o.isNull("srtUri")) null else o.getString("srtUri"),
                srtName = if (o.isNull("srtName")) null else o.getString("srtName"),
                cues = (0 until cues.length()).map {
                    val c = cues.getJSONObject(it)
                    Cue(c.getLong("s"), c.getLong("e"), c.getString("t"))
                },
                voiceMs = o.optLong("voiceMs", 0L),
                settings = readSettings(o.optJSONObject("settings")),
                sceneTransitions = readOverrides(o.optJSONObject("overrides")),
                sceneEffects = readMap(o.optJSONObject("effects")) { effectFromJson(it) },
                scenePops = readMap(o.optJSONObject("pops")) { popFromJson(it) },
                sceneSounds = readMap(o.optJSONObject("sceneSounds")) { cueFromJson(it) },
                audio = readAudio(o.optJSONObject("audio")),
                captions = readCaptions(o.optJSONObject("captions")),
                captionOwn = o.optJSONObject("capown")?.let { m -> m.keys().asSequence().mapNotNull { k -> k.toIntOrNull()?.let { i -> i to capLookFromJson(m.getJSONObject(k)) } }.toMap() } ?: emptyMap(),
                logo = readLogo(o.optJSONObject("logo")),
                mode = enumOr(o.optString("mode"), ProjectMode.SRT),
                sceneLooks = readSingles(o.optJSONObject("looks")) { lookFromJson(it) },
                sceneMasks = readSingles(o.optJSONObject("masks")) { maskFromJson(it) },
                noteText = o.optString("noteText", ""),
                noteItems = o.optJSONArray("noteItems")?.let { a ->
                    (0 until a.length()).map { k -> a.getJSONObject(k).let { c -> CheckItem(c.optLong("i", k.toLong()), c.optString("t", ""), c.optBoolean("d", false)) } }
                } ?: emptyList()
            )
        } catch (e: Exception) {
            null
        }
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        try { if (name == null) fallback else enumValueOf<E>(name) } catch (e: Exception) { fallback }

    private fun readSettings(o: JSONObject?): Settings {
        val d = Settings()
        if (o == null) return d
        return Settings(
            quality = enumOr(o.optString("quality"), d.quality),
            fps = o.optInt("fps", d.fps),
            zoom = enumOr(o.optString("zoom"), d.zoom),
            transitionsOn = o.optBoolean("trOn", d.transitionsOn),
            defaultTransition = enumOr(o.optString("trDefault"), d.defaultTransition),
            transitionMs = o.optInt("trMs", d.transitionMs),
            minSceneMs = o.optInt("minMs", d.minSceneMs),
            sharpen = o.optDouble("sharp", 0.0).toFloat(),
            randomTransitions = o.optBoolean("rndTr", d.randomTransitions),
            seed = o.optInt("seed", d.seed),
            watermark = o.optBoolean("wm", d.watermark),
            transitionPool = o.optJSONArray("trPool")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
            soundPool = o.optJSONArray("sndPool")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
            shape = if (o.optBoolean("shapeV2", false)) enumOr(o.optString("shape"), d.shape) else VideoShape.AUTO,
            fitBackground = enumOr(o.optString("fitBg"), d.fitBackground),
            partSec = o.optInt("partSec", 0),
            title = o.optString("title", ""),
            titleSec = o.optInt("titleSec", d.titleSec),
            showPartLabel = o.optBoolean("partLabel", true),
            badgeColour = o.optInt("badgeCol", d.badgeColour),
            blurAmount = o.optInt("blurAmt", d.blurAmount),
            focus = o.optInt("focus", 0),
            clipSound = o.optBoolean("clipSnd", true),
            bgColour = o.optInt("bgCol", d.bgColour),
            bgImage = o.optString("bgImg", "").ifEmpty { null },
            watermarkCorner = o.optInt("wmCorner", -1),
            sharpExport = o.optBoolean("sharp", true)
        )
    }

    private fun lookToJson(l: SceneLook) = JSONObject().put("r", l.rotate.toDouble()).put("f", l.flipH).put("o", l.opacity.toDouble())
        .put("b", l.brightness.toDouble()).put("c", l.contrast.toDouble()).put("s", l.saturation.toDouble())

    private fun lookFromJson(o: JSONObject) = SceneLook(
        rotate = o.optDouble("r", 0.0).toFloat(), flipH = o.optBoolean("f", false), opacity = o.optDouble("o", 1.0).toFloat(),
        brightness = o.optDouble("b", 0.0).toFloat(), contrast = o.optDouble("c", 1.0).toFloat(), saturation = o.optDouble("s", 1.0).toFloat()
    )

    private fun maskToJson(m: MaskSpec) = JSONObject().put("shape", m.shape.name).put("size", m.size.toDouble())
        .put("f", m.feather.toDouble()).put("inv", m.invert).put("x", m.x.toDouble()).put("y", m.y.toDouble())

    private fun maskFromJson(o: JSONObject) = MaskSpec(
        shape = enumOr(o.optString("shape"), MaskShape.CIRCLE), size = o.optDouble("size", 0.7).toFloat(),
        feather = o.optDouble("f", 0.05).toFloat(), invert = o.optBoolean("inv", false),
        x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat()
    )

    private fun <T> readSingles(o: JSONObject?, parse: (JSONObject) -> T): Map<Int, T> {
        val out = HashMap<Int, T>()
        if (o == null) return out
        for (key in o.keys()) {
            val index = key.toIntOrNull() ?: continue
            val item = o.optJSONObject(key) ?: continue
            out[index] = parse(item)
        }
        return out
    }

    private fun soundToJson(s: SoundRef) = JSONObject().put("s", s.source).put("n", s.name)
    private fun soundFromJson(o: JSONObject?): SoundRef? = if (o == null || !o.has("s")) null else SoundRef(o.getString("s"), o.optString("n", "Sound"))

    private fun cueToJson(c: SoundCue) = JSONObject().put("id", c.id).put("snd", soundToJson(c.sound)).put("at", c.atSec.toDouble()).put("v", c.volume.toDouble()).put("d", c.durSec.toDouble()).put("fi", c.fadeIn.toDouble()).put("fo", c.fadeOut.toDouble()).put("of", c.offsetSec.toDouble()).put("lp", c.loop)
    private fun cueFromJson(o: JSONObject): SoundCue =
        SoundCue(o.optLong("id"), soundFromJson(o.optJSONObject("snd")) ?: SoundRef(SoundRef.PREFIX + "pop", "Pop"), o.optDouble("at", 0.0).toFloat(), o.optDouble("v", 0.8).toFloat(), o.optDouble("d", 0.0).toFloat(), o.optDouble("fi", 0.0).toFloat(), o.optDouble("fo", 0.0).toFloat(), o.optDouble("of", 0.0).toFloat(), o.optBoolean("lp", false))

    private fun readAudio(o: JSONObject?): AudioSettings {
        val d = AudioSettings()
        if (o == null) return d
        return AudioSettings(
            voiceBoost = o.optDouble("boost", 1.0).toFloat(), music = soundFromJson(o.optJSONObject("music")),
            musicVolume = o.optDouble("mv", d.musicVolume.toDouble()).toFloat(), duck = o.optBoolean("duck", true),
            transitionSound = soundFromJson(o.optJSONObject("trs")), randomTransitionSound = o.optBoolean("rts", d.randomTransitionSound), transitionVolume = o.optDouble("tv", d.transitionVolume.toDouble()).toFloat(),
            popSound = soundFromJson(o.optJSONObject("pps")), popVolume = o.optDouble("pv", d.popVolume.toDouble()).toFloat()
        )
    }

    private fun capLookToJson(l: CaptionLook) = JSONObject()
        .put("size", l.size.toDouble()).put("c", l.colour).put("font", l.font.name).put("x", l.x.toDouble()).put("y", l.y.toDouble())
        .put("edge", l.edge).put("ec", l.edgeColour).put("sh", l.shadow).put("shc", l.shadowColour).put("shb", l.shadowBlur.toDouble())
        .put("box", l.box).put("bc", l.boxColour).put("ba", l.boxAlpha.toDouble()).put("hi", l.hilite).put("hc", l.hiliteColour).put("ln", l.lines)

    private fun capLookFromJson(o: JSONObject): CaptionLook {
        val d = CaptionLook()
        // older projects kept only a place (0 bottom, 1 middle, 2 top)
        val oldY = when (o.optInt("place", 0)) { 1 -> 0.5f; 2 -> 0.12f; else -> d.y }
        return CaptionLook(
            size = o.optDouble("size", d.size.toDouble()).toFloat(), colour = o.optInt("c", d.colour), font = enumOr(o.optString("font"), PopFont.BOLD),
            x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", oldY.toDouble()).toFloat(),
            edge = o.optBoolean("edge", true), edgeColour = o.optInt("ec", d.edgeColour),
            shadow = o.optBoolean("sh", false), shadowColour = o.optInt("shc", d.shadowColour), shadowBlur = o.optDouble("shb", 0.5).toFloat(),
            box = o.optBoolean("box", false), boxColour = o.optInt("bc", d.boxColour), boxAlpha = o.optDouble("ba", 0.7).toFloat(),
            hilite = o.optBoolean("hi", false), hiliteColour = o.optInt("hc", d.hiliteColour), lines = o.optInt("ln", 0).coerceIn(0, 3)
        )
    }

    private fun readCaptions(o: JSONObject?): CaptionSettings {
        if (o == null) return CaptionSettings()
        return CaptionSettings(o.optBoolean("on", false), capLookFromJson(o), o.optBoolean("all", false))
    }

    private fun readLogo(o: JSONObject?): LogoSettings {
        val d = LogoSettings()
        if (o == null) return d
        return LogoSettings(
            uri = if (o.has("uri")) o.getString("uri") else null, name = if (o.has("name")) o.getString("name") else null,
            corner = o.optInt("corner", d.corner), size = o.optDouble("size", d.size.toDouble()).toFloat(), opacity = o.optDouble("op", d.opacity.toDouble()).toFloat()
        )
    }

    private fun readOverrides(o: JSONObject?): Map<Int, TransitionType> {
        val out = HashMap<Int, TransitionType>()
        if (o == null) return out
        for (key in o.keys()) {
            val index = key.toIntOrNull() ?: continue
            out[index] = enumOr(o.optString(key), TransitionType.FADE)
        }
        return out
    }

    private fun effectToJson(e: Effect) = JSONObject()
        .put("id", e.id).put("type", e.type.name).put("i", e.intensity.toDouble()).put("s", e.speed.toDouble())
        .put("c", e.colour).put("x", e.x.toDouble()).put("y", e.y.toDouble()).put("w", e.w.toDouble()).put("h", e.h.toDouble())
        .put("st", e.startSec.toDouble()).put("d", e.durSec.toDouble())
        .put("br", JSONArray(e.brush.map { it.toDouble() })).put("bw", e.brushW.toDouble()).put("rt", e.rot.toDouble()).put("kx", e.skx.toDouble()).put("ky", e.sky.toDouble()).put("sty", e.style).put("ln", e.lean.toDouble())
        .also { o -> e.sound?.let { o.put("snd", soundToJson(it)).put("sv", e.soundVol.toDouble()).put("sl", e.soundLoop) } }

    private fun effectFromJson(o: JSONObject): Effect {
        val d = Effect(0L, EffectType.SNOW)
        return Effect(
            id = o.optLong("id"), type = enumOr(o.optString("type"), EffectType.SNOW),
            intensity = o.optDouble("i", d.intensity.toDouble()).toFloat(), speed = o.optDouble("s", d.speed.toDouble()).toFloat(),
            colour = o.optInt("c", 0), x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat(),
            w = o.optDouble("w", 1.0).toFloat(), h = o.optDouble("h", 1.0).toFloat(),
            startSec = o.optDouble("st", 0.0).toFloat(), durSec = o.optDouble("d", 0.0).toFloat(),
            brush = o.optJSONArray("br")?.let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } } ?: emptyList(),
            brushW = o.optDouble("bw", 0.12).toFloat(),
            rot = o.optDouble("rt", 0.0).toFloat(), skx = o.optDouble("kx", 0.0).toFloat(), sky = o.optDouble("ky", 0.0).toFloat(),
            style = o.optInt("sty", 0), lean = o.optDouble("ln", 0.0).toFloat(),
            sound = soundFromJson(o.optJSONObject("snd")), soundVol = o.optDouble("sv", 0.7).toFloat(), soundLoop = o.optBoolean("sl", false)
        )
    }

    private fun popToJson(p: Pop): JSONObject {
        val o = JSONObject()
            .put("id", p.id).put("kind", p.kind.name).put("text", p.text).put("c", p.colour)
            .put("x", p.x.toDouble()).put("y", p.y.toDouble()).put("size", p.size.toDouble()).put("angle", p.angle.toDouble())
            .put("st", p.startSec.toDouble()).put("d", p.durSec.toDouble()).put("anim", p.anim.name).put("op", p.opacity.toDouble())
        p.imageUri?.let { o.put("uri", it) }
        p.imageName?.let { o.put("iname", it) }
        p.toX?.let { o.put("tx", it.toDouble()) }
        p.toY?.let { o.put("ty", it.toDouble()) }
        p.mask?.let { o.put("mask", maskToJson(it)) }
        if (p.font != PopFont.BOLD) o.put("font", p.font.name)
        if (p.box) o.put("box", true)
        if (!p.edge) o.put("edge", false)
        p.sound?.let { o.put("snd", soundToJson(it)) }
        if (p.mute) o.put("mute", true)
        if (p.soundVol >= 0f) o.put("sv", p.soundVol.toDouble())
        if (p.live != 0) o.put("live", p.live)
        if (p.shape != 0) o.put("shape", p.shape)
        if (p.path.isNotEmpty()) o.put("path", JSONArray(p.path.map { it.toDouble() })).put("pa", p.pathAspect.toDouble()).put("sw", p.stroke.toDouble()).put("br", p.brush)
        return o
    }

    private fun popFromJson(o: JSONObject): Pop = Pop(
        id = o.optLong("id"), kind = enumOr(o.optString("kind"), PopKind.TEXT), text = o.optString("text", ""),
        imageUri = if (o.has("uri")) o.getString("uri") else null, imageName = if (o.has("iname")) o.getString("iname") else null,
        colour = o.optInt("c", 0xFFFFFFFF.toInt()), x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat(),
        size = o.optDouble("size", 0.4).toFloat(), angle = o.optDouble("angle", 0.0).toFloat(),
        startSec = o.optDouble("st", 0.5).toFloat(), durSec = o.optDouble("d", 2.5).toFloat(),
        anim = enumOr(o.optString("anim"), PopAnim.POP),
        toX = if (o.has("tx")) o.getDouble("tx").toFloat() else null, toY = if (o.has("ty")) o.getDouble("ty").toFloat() else null,
        mask = o.optJSONObject("mask")?.let { maskFromJson(it) },
        opacity = o.optDouble("op", 1.0).toFloat(),
        font = enumOr(o.optString("font"), PopFont.BOLD), box = o.optBoolean("box", false), edge = o.optBoolean("edge", true),
        sound = soundFromJson(o.optJSONObject("snd")), mute = o.optBoolean("mute", false),
        shape = o.optInt("shape", 0),
        soundVol = o.optDouble("sv", -1.0).toFloat(),
        live = o.optInt("live", 0),
        path = o.optJSONArray("path")?.let { a -> (0 until a.length()).map { a.getDouble(it).toFloat() } } ?: emptyList(),
        pathAspect = o.optDouble("pa", 1.78).toFloat(), stroke = o.optDouble("sw", 0.012).toFloat(), brush = o.optInt("br", 0)
    )

    private fun <T> readMap(o: JSONObject?, parse: (JSONObject) -> T): Map<Int, List<T>> {
        val out = HashMap<Int, List<T>>()
        if (o == null) return out
        for (key in o.keys()) {
            val index = key.toIntOrNull() ?: continue
            val arr = o.optJSONArray(key) ?: continue
            out[index] = (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        }
        return out
    }
}
