package com.loloapps.flowedit

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Saves the project to a backup file you can keep, and brings it back. */
object Backup {
    /** Writes the backup into Downloads/FlowEdit. Returns a message for the user. */
    fun save(ctx: Context, project: Project): String {
        return try {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            val name = "FlowEdit-backup-$stamp.json"
            val body = JSONObject().put("flowedit_backup", 1).put("project", JSONObject(Store(ctx).toText(project))).toString()
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FlowEdit")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("no file")
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            "Backup saved in your Downloads folder, in FlowEdit, as $name."
        } catch (e: Exception) {
            "I could not save the backup: ${e.message}"
        }
    }

    /** Reads a backup file. Null if it is not one of ours. */
    fun read(ctx: Context, uri: Uri): Project? {
        return try {
            val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return null
            val o = JSONObject(text)
            if (!o.has("flowedit_backup")) return null
            Store(ctx).fromText(o.getJSONObject("project").toString())
        } catch (e: Exception) {
            null
        }
    }
}
