package com.loloapps.flowedit

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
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

    /**
     * Keeps one clip open and gives pictures of single moments. Safe to call from several threads.
     * When the moments come one after the other (playing, or making the video) it reads the clip once, in order, like a video player,
     * which is many times faster than asking for every picture on its own. Jumps and backwards moments use the slower exact way.
     */
    class Reader(private val ctx: Context, private val uri: String) {
        private var retriever: MediaMetadataRetriever? = null
        private var ok = true
        private var opened = false
        private var closed = false
        private var rotation = 0
        private var decoder: ClipDecoder? = null
        private var decoderOk = true
        private var lastAsk = -1_000_000L

        private fun open() {
            if (opened) return
            opened = true
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(ctx, Uri.parse(uri))
                rotation = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                retriever = r
            } catch (e: Throwable) {
                ok = false
            }
        }

        @Synchronized
        fun frameAt(ms: Long, maxPx: Int, exact: Boolean): Bitmap? {
            if (closed) return null
            open()
            if (!ok) return null
            val step = ms - lastAsk
            lastAsk = ms
            if (decoderOk && step >= 0L && (exact || step <= 400L || (decoder != null && step <= 1500L))) {
                try {
                    val d = decoder ?: ClipDecoder(ctx, uri, rotation).also { decoder = it }
                    val b = d.frameAt(ms * 1000L, maxPx)
                    if (b != null) return b
                } catch (e: Throwable) {
                    decoderOk = false
                    try { decoder?.close() } catch (x: Throwable) { }
                    decoder = null
                }
            }
            return try {
                val option = if (exact) MediaMetadataRetriever.OPTION_CLOSEST else MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                retriever?.getFrameAtTime(ms * 1000L, option)?.let { shrink(it, maxPx) }
            } catch (e: Throwable) {
                null
            }
        }

        /** Lets go of the clip without making the caller wait for a picture that is still being made. */
        fun close() {
            closed = true
            Thread { releaseAll() }.start()
        }

        @Synchronized
        private fun releaseAll() {
            try { decoder?.close() } catch (e: Throwable) { }
            decoder = null
            try { retriever?.release() } catch (e: Throwable) { }
            retriever = null
            ok = false
        }
    }
}

/** Reads a video clip from the start to the end and hands out the picture for any moment that is not before the last one. */
internal class ClipDecoder(ctx: Context, uri: String, private val rotation: Int) {
    private val ex = MediaExtractor()
    private var codec: MediaCodec? = null
    private var frameUs = 33_333L
    private var inputDone = false
    private var outputDone = false
    private var lastPts = -1L
    private var heldPts = Long.MIN_VALUE
    private var heldPix: IntArray? = null
    private var heldW = 0
    private var heldH = 0
    private var heldMax = 0

    init {
        try {
            ex.setDataSource(ctx, Uri.parse(uri), null)
            var track = -1
            for (i in 0 until ex.trackCount) {
                val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/")) { track = i; break }
            }
            check(track >= 0) { "no video" }
            ex.selectTrack(track)
            val f = ex.getTrackFormat(track)
            if (f.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                val fps = try { f.getInteger(MediaFormat.KEY_FRAME_RATE) } catch (e: Throwable) { 0 }
                if (fps in 1..240) frameUs = 1_000_000L / fps
            }
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            val c = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME)!!)
            c.configure(f, null, null, 0)
            c.start()
            codec = c
        } catch (e: Throwable) {
            close()
            throw e
        }
    }

    fun close() {
        try { codec?.stop() } catch (e: Throwable) { }
        try { codec?.release() } catch (e: Throwable) { }
        codec = null
        try { ex.release() } catch (e: Throwable) { }
    }

    private fun held(): Bitmap? {
        val px = heldPix ?: return null
        return Bitmap.createBitmap(px, heldW, heldH, Bitmap.Config.ARGB_8888)
    }

    /** The picture shown at [targetUs] (microseconds into the clip), at most [maxPx] pixels on the long side. */
    fun frameAt(targetUs: Long, maxPx: Int): Bitmap? {
        val c = codec ?: return null
        if (heldPix != null && heldMax == maxPx && targetUs >= heldPts - frameUs / 2 && targetUs < heldPts + frameUs) return held()
        val needSeek = lastPts < 0L || targetUs < heldPts - frameUs || targetUs - lastPts > 1_500_000L
        if (needSeek) {
            ex.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            c.flush()
            inputDone = false
            outputDone = false
            lastPts = -1L
            heldPts = Long.MIN_VALUE
        }
        val info = MediaCodec.BufferInfo()
        val deadline = System.currentTimeMillis() + 15_000L
        while (!outputDone && System.currentTimeMillis() < deadline) {
            if (!inputDone) {
                val ib = c.dequeueInputBuffer(2_000)
                if (ib >= 0) {
                    val buf = c.getInputBuffer(ib)!!
                    val n = ex.readSampleData(buf, 0)
                    if (n < 0) {
                        c.queueInputBuffer(ib, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        c.queueInputBuffer(ib, 0, n, ex.sampleTime, 0)
                        ex.advance()
                    }
                }
            }
            val ob = c.dequeueOutputBuffer(info, 5_000)
            if (ob >= 0) {
                val pts = info.presentationTimeUs
                val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                var got = false
                if (info.size > 0) {
                    lastPts = pts
                    if (pts + frameUs > targetUs) {
                        val img = c.getOutputImage(ob)
                        if (img != null) {
                            try { convert(img, maxPx) } finally { img.close() }
                            heldPts = pts
                            heldMax = maxPx
                            got = true
                        }
                    }
                }
                c.releaseOutputBuffer(ob, false)
                if (eos) outputDone = true
                if (got) return held()
            }
        }
        return held()
    }

    private fun bytesOf(b: java.nio.ByteBuffer): ByteArray {
        val d = b.duplicate()
        d.rewind()
        val a = ByteArray(d.remaining())
        d.get(a)
        return a
    }

    private fun clamp(x: Int): Int = if (x < 0) 0 else if (x > 255) 255 else x

    /** Turns the decoder's colour picture into ordinary pixels, shrunk to [maxPx] and turned the right way up. */
    private fun convert(img: android.media.Image, maxPx: Int) {
        val crop = img.cropRect
        val sw = crop.width()
        val sh = crop.height()
        val x0 = crop.left
        val y0 = crop.top
        val rot = ((rotation % 360) + 360) % 360
        val dw = if (rot == 90 || rot == 270) sh else sw
        val dh = if (rot == 90 || rot == 270) sw else sh
        val k = minOf(1f, maxPx.toFloat() / maxOf(dw, dh))
        val ow = maxOf(2, (dw * k).toInt())
        val oh = maxOf(2, (dh * k).toInt())
        val planes = img.planes
        val yb = bytesOf(planes[0].buffer)
        val ub = bytesOf(planes[1].buffer)
        val vb = bytesOf(planes[2].buffer)
        val yRow = planes[0].rowStride
        val yPix = planes[0].pixelStride
        val uRow = planes[1].rowStride
        val uPix = planes[1].pixelStride
        val vRow = planes[2].rowStride
        val vPix = planes[2].pixelStride
        val existing = heldPix
        val out = if (existing != null && existing.size == ow * oh) existing else IntArray(ow * oh)
        val hd = sw >= 1280 || sh >= 720
        var n = 0
        for (oy in 0 until oh) {
            for (ox in 0 until ow) {
                val sx: Int
                val sy: Int
                when (rot) {
                    90 -> { sx = oy * sw / oh; sy = (ow - 1 - ox) * sh / ow }
                    180 -> { sx = (ow - 1 - ox) * sw / ow; sy = (oh - 1 - oy) * sh / oh }
                    270 -> { sx = (oh - 1 - oy) * sw / oh; sy = ox * sh / ow }
                    else -> { sx = ox * sw / ow; sy = oy * sh / oh }
                }
                val px = x0 + sx
                val py = y0 + sy
                val y = (yb[py * yRow + px * yPix].toInt() and 0xFF) - 16
                val u = (ub[(py shr 1) * uRow + (px shr 1) * uPix].toInt() and 0xFF) - 128
                val v = (vb[(py shr 1) * vRow + (px shr 1) * vPix].toInt() and 0xFF) - 128
                val r: Int
                val g: Int
                val b: Int
                if (hd) {
                    r = (298 * y + 459 * v + 128) shr 8
                    g = (298 * y - 55 * u - 136 * v + 128) shr 8
                    b = (298 * y + 541 * u + 128) shr 8
                } else {
                    r = (298 * y + 409 * v + 128) shr 8
                    g = (298 * y - 100 * u - 208 * v + 128) shr 8
                    b = (298 * y + 516 * u + 128) shr 8
                }
                out[n++] = (0xFF shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)
            }
        }
        heldPix = out
        heldW = ow
        heldH = oh
    }
}
