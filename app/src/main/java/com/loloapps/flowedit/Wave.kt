package com.loloapps.flowedit

import android.content.Context
import android.net.Uri
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.log10
import kotlin.math.sqrt

/** How loud a sound file is, every [STEP_MS] milliseconds. Used to draw the wave and to find the pauses. */
class Wave(val durationMs: Long, val level: FloatArray) {
    companion object { const val STEP_MS = 10 }

    /** Loudness (0..1) between two moments. The loudest part wins, so short sounds stay visible. */
    fun peak(fromMs: Long, toMs: Long): Float {
        val a = (fromMs / STEP_MS).toInt().coerceIn(0, level.size)
        val b = ((toMs + STEP_MS - 1) / STEP_MS).toInt().coerceIn(a, level.size)
        var m = 0f
        for (i in a until b) if (level[i] > m) m = level[i]
        return m
    }

    /** Quiet stretches (start, end) in milliseconds that last at least [minMs]. */
    fun pauses(minMs: Int = 120): List<Pair<Long, Long>> {
        if (level.isEmpty()) return emptyList()
        val db = FloatArray(level.size) { 20f * log10(level[it].coerceAtLeast(1e-5f)) }
        val sorted = db.sortedArray()
        val speech = sorted[(sorted.size * 0.9f).toInt().coerceIn(0, sorted.size - 1)]
        val limit = (speech - 22f).coerceIn(-50f, -26f)
        val out = ArrayList<Pair<Long, Long>>()
        var start = -1
        for (i in db.indices) {
            val quiet = db[i] < limit
            if (quiet && start < 0) start = i
            if ((!quiet || i == db.lastIndex) && start >= 0) {
                val end = if (quiet) i + 1 else i
                if ((end - start) * STEP_MS >= minMs) out.add(Pair(start * STEP_MS.toLong(), end * STEP_MS.toLong()))
                start = -1
            }
        }
        return out
    }
}

object WaveAnalysis {
    /**
     * Listens through the whole file once, straight from the decoder (no big temporary file).
     * Returns null if cancelled or the file has no sound. The result is remembered, so opening the same file again is instant.
     */
    fun analyze(ctx: Context, uri: Uri, work: File, progress: (Float) -> Unit, cancelled: () -> Boolean): Wave? {
        val hash = Integer.toHexString(uri.toString().hashCode())
        val cacheFile = File(work, "wave_$hash.bin")
        val pcmFile = File(work, "pcm_$hash.raw")
        val rateFile = File(work, "pcm_$hash.rate")
        val pcmTmp = File(work, "pcm_$hash.tmp")
        if (pcmFile.exists() && rateFile.exists()) readCache(cacheFile)?.let { return it }
        var pcmOut: BufferedOutputStream? = null
        var finishedOk = false
        val ex = MediaExtractor()
        var dec: MediaCodec? = null
        try {
            ex.setDataSource(ctx, uri, null)
            var track = -1
            for (i in 0 until ex.trackCount) {
                val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) { track = i; break }
            }
            if (track < 0) return null
            ex.selectTrack(track)
            val inFormat = ex.getTrackFormat(track)
            var rate = inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val totalUs = if (inFormat.containsKey(MediaFormat.KEY_DURATION)) inFormat.getLong(MediaFormat.KEY_DURATION) else 0L
            val codec = MediaCodec.createDecoderByType(inFormat.getString(MediaFormat.KEY_MIME)!!)
            dec = codec
            codec.configure(inFormat, null, null, 0)
            codec.start()
            val info = MediaCodec.BufferInfo()
            val po = BufferedOutputStream(FileOutputStream(pcmTmp), 1 shl 16)
            pcmOut = po
            val pcmBuf = ByteArray(16384)
            var pb = 0
            var pAcc = 0
            var pCnt = 0
            var pFr = 0
            var levels = FloatArray(if (totalUs > 0) (totalUs / 10_000L).toInt() + 200 else 200_000)
            var step = 0
            var carry = 0.0
            var carryFrames = 0
            var framesPerStep = (rate * Wave.STEP_MS / 1000).coerceAtLeast(1)
            var inputDone = false
            var finished = false
            var lastReport = 0L
            while (!finished) {
                if (cancelled()) return null
                if (!inputDone) {
                    val ib = codec.dequeueInputBuffer(5_000)
                    if (ib >= 0) {
                        val buf = codec.getInputBuffer(ib)!!
                        val n = ex.readSampleData(buf, 0)
                        if (n < 0) {
                            codec.queueInputBuffer(ib, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(ib, 0, n, ex.sampleTime, 0)
                            ex.advance()
                        }
                    }
                }
                val ob = codec.dequeueOutputBuffer(info, 5_000)
                if (ob == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = codec.outputFormat
                    rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    framesPerStep = (rate * Wave.STEP_MS / 1000).coerceAtLeast(1)
                } else if (ob >= 0) {
                    if (info.size > 0) {
                        val data = codec.getOutputBuffer(ob)!!
                        data.position(info.offset)
                        data.limit(info.offset + info.size)
                        val sb = data.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val frames = sb.remaining() / channels
                        // the same sound, half as many samples and one channel, for playing in the studio
                        for (fr in 0 until frames) {
                            for (c in 0 until channels) pAcc += sb.get(fr * channels + c)
                            pCnt += channels
                            pFr++
                            if (pFr == 2) {
                                val m = pAcc / pCnt
                                pcmBuf[pb++] = (m and 0xFF).toByte()
                                pcmBuf[pb++] = ((m shr 8) and 0xFF).toByte()
                                if (pb >= pcmBuf.size) { po.write(pcmBuf, 0, pb); pb = 0 }
                                pAcc = 0; pCnt = 0; pFr = 0
                            }
                        }
                        var f = 0
                        while (f < frames) {
                            val s = sb.get(f * channels) / 32768.0
                            carry += s * s
                            carryFrames++
                            if (carryFrames >= (framesPerStep + 1) / 2) {
                                if (step >= levels.size) levels = levels.copyOf(levels.size * 2)
                                levels[step++] = sqrt(carry / carryFrames).toFloat()
                                carry = 0.0
                                carryFrames = 0
                            }
                            f += 2 // every second sample is plenty to measure loudness
                        }
                        val now = System.nanoTime()
                        if (totalUs > 0 && now - lastReport > 200_000_000L) {
                            lastReport = now
                            progress((info.presentationTimeUs.toFloat() / totalUs).coerceIn(0f, 1f))
                        }
                    }
                    codec.releaseOutputBuffer(ob, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) finished = true
                }
            }
            if (carryFrames > 0) {
                if (step >= levels.size) levels = levels.copyOf(levels.size + 1)
                levels[step++] = sqrt(carry / carryFrames).toFloat()
            }
            val wave = Wave(step * Wave.STEP_MS.toLong(), levels.copyOf(step))
            if (pb > 0) po.write(pcmBuf, 0, pb)
            po.flush()
            po.close()
            pcmOut = null
            if (pcmTmp.renameTo(pcmFile)) {
                try { rateFile.writeText((rate / 2).toString()) } catch (e: Exception) { }
            }
            writeCache(cacheFile, wave)
            finishedOk = true
            return wave
        } finally {
            try { pcmOut?.close() } catch (e: Exception) { }
            if (!finishedOk) pcmTmp.delete()
            try { dec?.stop() } catch (e: Exception) { }
            try { dec?.release() } catch (e: Exception) { }
            ex.release()
        }
    }

    /** The sound made by [analyze] for playing in the studio: the file and its sample rate. */
    fun pcmFor(work: File, uri: Uri): Pair<File, Int>? {
        val hash = Integer.toHexString(uri.toString().hashCode())
        val f = File(work, "pcm_$hash.raw")
        val r = File(work, "pcm_$hash.rate")
        if (!f.exists() || !r.exists()) return null
        val rate = try { r.readText().trim().toInt() } catch (e: Exception) { return null }
        return if (rate >= 4000 && f.length() > 1000) Pair(f, rate) else null
    }

    private fun readCache(f: File): Wave? = try {
        if (!f.exists()) null else DataInputStream(BufferedInputStream(FileInputStream(f))).use { d ->
            val dur = d.readLong()
            val n = d.readInt()
            if (n < 0 || n > 50_000_000) null else {
                val a = FloatArray(n)
                for (i in 0 until n) a[i] = d.readFloat()
                Wave(dur, a)
            }
        }
    } catch (e: Exception) { null }

    private fun writeCache(f: File, w: Wave) {
        try {
            DataOutputStream(BufferedOutputStream(FileOutputStream(f))).use { d ->
                d.writeLong(w.durationMs)
                d.writeInt(w.level.size)
                for (v in w.level) d.writeFloat(v)
            }
        } catch (e: Exception) { }
    }
}
