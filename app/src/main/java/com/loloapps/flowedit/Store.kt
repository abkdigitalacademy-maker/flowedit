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
                voiceMs = o.optLong("voiceMs", 0L)
            )
        } catch (e: Exception) {
            null
        }
    }
}
