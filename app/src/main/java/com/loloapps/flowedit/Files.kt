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

/** Width divided by height of a picture or video clip, as it will be seen. Falls back to 16:9 if it cannot be read. */
fun mediaAspect(ctx: Context, uri: Uri, video: Boolean): Float {
    return try {
        if (video) {
            val r = android.media.MediaMetadataRetriever()
            try {
                r.setDataSource(ctx, uri)
                var w = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                var h = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rot = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                if (rot == 90 || rot == 270) { val x = w; w = h; h = x }
                if (w > 0 && h > 0) w.toFloat() / h else 16f / 9f
            } finally {
                try { r.release() } catch (e: Throwable) { }
            }
        } else {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
            if (o.outWidth > 0 && o.outHeight > 0) o.outWidth.toFloat() / o.outHeight else 16f / 9f
        }
    } catch (e: Throwable) {
        16f / 9f
    }
}

/** A picture, or a video clip (with its length) if the file is a video. */
fun makePicture(ctx: Context, uri: Uri, name: String): Picture {
    if (VideoFrames.isVideo(ctx, uri)) {
        val d = VideoFrames.probe(ctx, uri)
        if (d > 0L) return Picture(uri.toString(), name, d.coerceIn(300L, 600_000L), true, d, aspect = mediaAspect(ctx, uri, true))
    }
    return Picture(uri.toString(), name, aspect = mediaAspect(ctx, uri, false))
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
