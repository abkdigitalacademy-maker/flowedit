package com.loloapps.flowedit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns

fun displayName(ctx: Context, uri: Uri): String {
    try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getString(0)
                if (!n.isNullOrEmpty()) return n
            }
        }
    } catch (e: Exception) {
    }
    return uri.lastPathSegment ?: "file"
}

/** Ask Android to keep our right to read this file after the app restarts. */
fun keepAccess(ctx: Context, uri: Uri) {
    try {
        ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (e: Exception) {
    }
}

/** A picture, or a video clip (with its length) if the file is a video. */
fun makePicture(ctx: Context, uri: Uri, name: String): Picture {
    if (VideoFrames.isVideo(ctx, uri)) {
        val d = VideoFrames.probe(ctx, uri)
        if (d > 0L) return Picture(uri.toString(), name, d.coerceIn(300L, 600_000L), true, d)
    }
    return Picture(uri.toString(), name)
}

/** Compares names the way people read them: pic2 comes before pic10. */
fun naturalCompare(a: String, b: String): Int {
    val parts = Regex("\\d+|\\D+")
    val pa = parts.findAll(a.lowercase()).map { it.value }.toList()
    val pb = parts.findAll(b.lowercase()).map { it.value }.toList()
    for (i in 0 until minOf(pa.size, pb.size)) {
        val x = pa[i]
        val y = pb[i]
        val c = if (x[0].isDigit() && y[0].isDigit()) {
            val nx = x.trimStart('0').ifEmpty { "0" }
            val ny = y.trimStart('0').ifEmpty { "0" }
            if (nx.length != ny.length) nx.length.compareTo(ny.length) else nx.compareTo(ny)
        } else x.compareTo(y)
        if (c != 0) return c
    }
    return pa.size.compareTo(pb.size)
}

fun folderName(tree: Uri): String =
    try {
        DocumentsContract.getTreeDocumentId(tree).substringAfterLast(':').substringAfterLast('/')
    } catch (e: Exception) {
        "folder"
    }

/** All pictures directly inside the chosen folder, in natural name order. */
fun listFolderPictures(ctx: Context, tree: Uri): List<Picture> {
    val out = ArrayList<Picture>()
    val rootId = DocumentsContract.getTreeDocumentId(tree)
    val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
    val columns = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE
    )
    ctx.contentResolver.query(kids, columns, null, null, null)?.use { c ->
        while (c.moveToNext()) {
            val mime = c.getString(2) ?: ""
            if (mime.startsWith("image/") || mime.startsWith("video/")) {
                val doc = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
                out.add(makePicture(ctx, doc, c.getString(1) ?: ""))
            }
        }
    }
    return out.sortedWith { a, b -> naturalCompare(a.name, b.name) }
}
