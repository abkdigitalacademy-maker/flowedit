package com.loloapps.flowedit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Saves the project to one small file, so nothing is lost when the app closes. */
class Store(private val ctx: Context) {
    private val file: File get() = File(ctx.filesDir, "project.json")

    fun save(p: Project) {
        try {
            val o = JSONObject()
            o.put("pictures", JSONArray().also { arr ->
                p.pictures.forEach { arr.put(JSONObject().put("u", it.uri).put("n", it.name)) }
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
                .put("trMs", s.transitionMs).put("minMs", s.minSceneMs))
            o.put("overrides", JSONObject().also { ov -> p.sceneTransitions.forEach { (k, v) -> ov.put(k.toString(), v.name) } })
            o.put("effects", JSONObject().also { m ->
                p.sceneEffects.forEach { (k, list) -> if (list.isNotEmpty()) m.put(k.toString(), JSONArray().also { a -> list.forEach { a.put(effectToJson(it)) } }) }
            })
            o.put("pops", JSONObject().also { m ->
                p.scenePops.forEach { (k, list) -> if (list.isNotEmpty()) m.put(k.toString(), JSONArray().also { a -> list.forEach { a.put(popToJson(it)) } }) }
            })
            o.put("cues", JSONArray().also { arr ->
                p.cues.forEach { arr.put(JSONObject().put("s", it.startMs).put("e", it.endMs).put("t", it.text)) }
            })
            val tmp = File(ctx.filesDir, "project.tmp")
            tmp.writeText(o.toString())
            tmp.renameTo(file)
        } catch (e: Exception) {
        }
    }

    fun load(): Project? {
        return try {
            if (!file.exists()) return null
            val o = JSONObject(file.readText())
            val pics = o.getJSONArray("pictures")
            val cues = o.getJSONArray("cues")
            Project(
                pictures = (0 until pics.length()).map { Picture(pics.getJSONObject(it).getString("u"), pics.getJSONObject(it).getString("n")) },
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
                scenePops = readMap(o.optJSONObject("pops")) { popFromJson(it) }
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
            minSceneMs = o.optInt("minMs", d.minSceneMs)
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

    private fun effectFromJson(o: JSONObject): Effect {
        val d = Effect(0L, EffectType.SNOW)
        return Effect(
            id = o.optLong("id"), type = enumOr(o.optString("type"), EffectType.SNOW),
            intensity = o.optDouble("i", d.intensity.toDouble()).toFloat(), speed = o.optDouble("s", d.speed.toDouble()).toFloat(),
            colour = o.optInt("c", 0), x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat(),
            w = o.optDouble("w", 1.0).toFloat(), h = o.optDouble("h", 1.0).toFloat(),
            startSec = o.optDouble("st", 0.0).toFloat(), durSec = o.optDouble("d", 0.0).toFloat()
        )
    }

    private fun popToJson(p: Pop): JSONObject {
        val o = JSONObject()
            .put("id", p.id).put("kind", p.kind.name).put("text", p.text).put("c", p.colour)
            .put("x", p.x.toDouble()).put("y", p.y.toDouble()).put("size", p.size.toDouble()).put("angle", p.angle.toDouble())
            .put("st", p.startSec.toDouble()).put("d", p.durSec.toDouble()).put("anim", p.anim.name)
        p.imageUri?.let { o.put("uri", it) }
        p.imageName?.let { o.put("iname", it) }
        p.toX?.let { o.put("tx", it.toDouble()) }
        p.toY?.let { o.put("ty", it.toDouble()) }
        return o
    }

    private fun popFromJson(o: JSONObject): Pop = Pop(
        id = o.optLong("id"), kind = enumOr(o.optString("kind"), PopKind.TEXT), text = o.optString("text", ""),
        imageUri = if (o.has("uri")) o.getString("uri") else null, imageName = if (o.has("iname")) o.getString("iname") else null,
        colour = o.optInt("c", 0xFFFFFFFF.toInt()), x = o.optDouble("x", 0.5).toFloat(), y = o.optDouble("y", 0.5).toFloat(),
        size = o.optDouble("size", 0.4).toFloat(), angle = o.optDouble("angle", 0.0).toFloat(),
        startSec = o.optDouble("st", 0.5).toFloat(), durSec = o.optDouble("d", 2.5).toFloat(),
        anim = enumOr(o.optString("anim"), PopAnim.POP),
        toX = if (o.has("tx")) o.getDouble("tx").toFloat() else null, toY = if (o.has("ty")) o.getDouble("ty").toFloat() else null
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
