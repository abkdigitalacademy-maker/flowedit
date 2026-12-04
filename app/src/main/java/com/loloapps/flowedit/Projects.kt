package com.loloapps.flowedit

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the home page shows for one project. */
data class ProjectInfo(
    val id: String, val name: String, val modified: Long,
    val scenes: Int, val durationMs: Long, val thumb: String?
)

/** The list of projects. Each project is its own file; this keeps their names and little summaries. */
class Projects(private val ctx: Context) {
    private val dir: File = File(ctx.filesDir, "projects").also { it.mkdirs() }
    private val indexFile = File(dir, "index.json")

    @Synchronized
    fun list(): List<ProjectInfo> {
        return try {
            if (!indexFile.exists()) emptyList() else {
                val arr = JSONArray(indexFile.readText())
                (0 until arr.length()).map {
                    val o = arr.getJSONObject(it)
                    ProjectInfo(
                        o.getString("id"), o.optString("name", "Project"), o.optLong("modified"),
                        o.optInt("scenes"), o.optLong("duration"), if (o.isNull("thumb")) null else o.optString("thumb")
                    )
                }.sortedByDescending { it.modified }
            }
        } catch (e: Exception) { emptyList() }
    }

    @Synchronized
    private fun write(all: List<ProjectInfo>): List<ProjectInfo> {
        try {
            val arr = JSONArray()
            all.forEach {
                arr.put(JSONObject().put("id", it.id).put("name", it.name).put("modified", it.modified)
                    .put("scenes", it.scenes).put("duration", it.durationMs).put("thumb", it.thumb ?: JSONObject.NULL))
            }
            val tmp = File(dir, "index.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(indexFile)
        } catch (e: Exception) { }
        return all.sortedByDescending { it.modified }
    }

    fun newId(): String = System.currentTimeMillis().toString()

    /** A name like "Project 1204-2" (the day, and which one of that day). */
    fun defaultName(): String {
        val day = SimpleDateFormat("MMdd", Locale.US).format(Date())
        val used = list().count { it.name.startsWith("Project $day") }
        return "Project $day-${used + 1}"
    }

    /** Records that a project was saved, with its fresh summary. */
    fun touch(id: String, p: Project, name: String? = null): List<ProjectInfo> {
        val all = list().toMutableList()
        val old = all.firstOrNull { it.id == id }
        all.removeAll { it.id == id }
        all.add(ProjectInfo(id, name ?: old?.name ?: defaultName(), System.currentTimeMillis(), p.scenes.size, p.totalMs, p.pictures.firstOrNull()?.uri))
        return write(all)
    }

    fun rename(id: String, name: String): List<ProjectInfo> {
        val all = list().map { if (it.id == id) it.copy(name = name.trim().ifEmpty { it.name }) else it }
        return write(all)
    }

    fun delete(id: String): List<ProjectInfo> {
        try { File(dir, "$id.json").delete() } catch (e: Exception) { }
        return write(list().filter { it.id != id })
    }

    fun duplicate(id: String): List<ProjectInfo> {
        val src = list().firstOrNull { it.id == id } ?: return list()
        val from = File(dir, "$id.json")
        if (!from.exists()) return list()
        var copyId = newId()
        while (File(dir, "$copyId.json").exists()) copyId += "1"
        from.copyTo(File(dir, "$copyId.json"), overwrite = true)
        return write(list() + src.copy(id = copyId, name = src.name + " copy", modified = System.currentTimeMillis()))
    }

    /** The first time after an update: the one project from before becomes the first entry in the list. */
    fun migrateLegacy(): List<ProjectInfo> {
        val legacy = File(ctx.filesDir, "project.json")
        if (list().isNotEmpty() || !legacy.exists()) return list()
        return try {
            val id = newId()
            legacy.copyTo(File(dir, "$id.json"), overwrite = true)
            legacy.renameTo(File(ctx.filesDir, "project.json.old"))
            val p = Store(ctx, id).load()
            if (p == null) list() else touch(id, p, "My first project")
        } catch (e: Exception) { list() }
    }
}
