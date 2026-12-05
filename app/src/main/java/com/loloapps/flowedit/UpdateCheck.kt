package com.loloapps.flowedit

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Asks a small public text file whether a newer FlowEdit exists.
 * The file (latest.json) looks like: {"code": 15, "name": "1.14", "url": "https://...", "note": "What is new"}.
 * Leave [UPDATE_URL] empty to switch the check off. Nothing is sent about the user.
 */
const val UPDATE_URL = "https://raw.githubusercontent.com/abkdigitalacademy-maker/flowedit-updates/main/latest.json"

data class UpdateInfo(val code: Int, val name: String, val url: String, val note: String)

object UpdateCheck {
    /** The newer version, or null (none, no internet, or the file is not there). Call from a background thread. */
    @Suppress("DEPRECATION")
    fun fetch(ctx: Context): UpdateInfo? {
        if (UPDATE_URL.isEmpty()) return null
        return try {
            val c = URL(UPDATE_URL).openConnection() as HttpURLConnection
            c.connectTimeout = 6000
            c.readTimeout = 6000
            val text = try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
            val o = JSONObject(text)
            val mine = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionCode
            val info = UpdateInfo(o.optInt("code", 0), o.optString("name", ""), o.optString("url", ""), o.optString("note", ""))
            if (info.code > mine) info else null
        } catch (e: Throwable) {
            null
        }
    }
}
