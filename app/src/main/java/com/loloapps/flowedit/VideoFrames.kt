package com.loloapps.flowedit

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri

/** Everything about video clips: how long they are, which moment of the clip a scene shows, and pictures of single moments. */
object VideoFrames {
    /** Length of a video file in milliseconds, or 0 if it is not a video. */
    fun probe(ctx: Context, uri: Uri): Long {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            if (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == null) 0L
            else r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (e: Throwable) {
            0L
        } finally {
            try { r.release() } catch (e: Throwable) { }
        }
    }

    fun isVideo(ctx: Context, uri: Uri): Boolean {
        val type = try { ctx.contentResolver.getType(uri) } catch (e: Exception) { null }
        return type != null && type.startsWith("video/")
    }

    /** How long the part of the clip that plays lasts on screen, in milliseconds. */
    fun playedMs(pic: Picture): Long {
        val source = (pic.clipMs - pic.startMs).coerceAtLeast(100L)
        return (source / pic.speed.coerceIn(0.1f, 8f)).toLong().coerceAtLeast(100L)
    }

    /** Which moment of the clip is shown [localMs] after the scene starts. Past the end, the last picture is held. */
    fun sourceMs(pic: Picture, localMs: Long): Long = sourceMs(pic.clipMs, pic.startMs, pic.speed, pic.reverse, localMs)

    fun sourceMs(clipMs: Long, startMs: Long, speed: Float, reverse: Boolean, localMs: Long): Long {
        val length = (clipMs - startMs).coerceAtLeast(100L)
        val played = (localMs.coerceAtLeast(0L) * speed.coerceIn(0.1f, 8f)).toLong().coerceIn(0L, length - 1L)
        val at = if (reverse) startMs + (length - 1L - played) else startMs + played
        return at.coerceIn(0L, (clipMs - 1L).coerceAtLeast(0L))
    }

    /** A small picture of the first moment of a clip (used for thumbnails). */
    fun thumb(ctx: Context, uri: Uri, maxPx: Int): Bitmap? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(ctx, uri)
            r.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { shrink(it, maxPx) }
        } catch (e: Throwable) {
            null
        } finally {
            try { r.release() } catch (e: Throwable) { }
        }
    }

    internal fun shrink(bmp: Bitmap, maxPx: Int): Bitmap {
        val big = maxOf(bmp.width, bmp.height)
        if (big <= maxPx) return bmp
        val k = maxPx.toFloat() / big
        val scaled = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true)
        if (scaled !== bmp) bmp.recycle()
        return scaled
    }

    /** Keeps one clip open and gives pictures of single moments. Safe to call from several threads. */
    class Reader(ctx: Context, uri: String) {
        private val retriever = MediaMetadataRetriever()
        private var ok = true

        init {
            try { retriever.setDataSource(ctx, Uri.parse(uri)) } catch (e: Throwable) { ok = false }
        }

        @Synchronized
        fun frameAt(ms: Long, maxPx: Int, exact: Boolean): Bitmap? {
            if (!ok) return null
            return try {
                val option = if (exact) MediaMetadataRetriever.OPTION_CLOSEST else MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                retriever.getFrameAtTime(ms * 1000L, option)?.let { shrink(it, maxPx) }
            } catch (e: Throwable) {
                null
            }
        }

        @Synchronized
        fun close() {
            try { retriever.release() } catch (e: Throwable) { }
            ok = false
        }
    }
}
