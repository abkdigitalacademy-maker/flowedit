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
                sceneTransitions = readOverrides(o.optJSONObject("overrides"))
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
}
