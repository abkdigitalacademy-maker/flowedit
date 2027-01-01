package com.loloapps.flowedit

import android.content.Context
import android.net.Uri
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.InputStream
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

    /** Stretches (start, end) in milliseconds that are completely silent for at least [minMs]. */
    fun silentStretches(minMs: Int): List<Pair<Long, Long>> {
        val out = ArrayList<Pair<Long, Long>>()
        var start = -1
        for (i in level.indices) {
            val silent = level[i] < 0.0002f
            if (silent && start < 0) start = i
            if ((!silent || i == level.lastIndex) && start >= 0) {
                val end = if (silent) i + 1 else i
                if ((end - start) * STEP_MS >= minMs) out.add(Pair(start * STEP_MS.toLong(), end * STEP_MS.toLong()))
                start = -1
            }
        }
        return out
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
    private fun keyOf(uri: Uri) = Integer.toHexString(uri.toString().hashCode())

    /** The size and date of the file, so a voice-over that was replaced under the same name is read again. */
    private fun signature(ctx: Context, uri: Uri): String {
        var size = -1L
        var mod = -1L
        try { ctx.contentResolver.openFileDescriptor(uri, "r")?.use { size = it.statSize } } catch (e: Exception) { }
        try {
            ctx.contentResolver.query(uri, arrayOf("last_modified"), null, null, null)?.use { c ->
                if (c.moveToFirst()) mod = c.getLong(0)
            }
        } catch (e: Exception) { }
        return "$size|$mod"
    }

    /** Throws away what was remembered about this voice-over (the wave, the sound, the word timings), so it is read again. */
    fun forget(work: File, uri: Uri) {
        val h = keyOf(uri)
        work.listFiles()?.forEach { f ->
            val n = f.name
            if (n.startsWith("wave2_$h") || n.startsWith("pcm2_$h") || n.startsWith("words_pcm2_$h")) try { f.delete() } catch (e: Exception) { }
        }
    }

    /** Collects the sound one frame at a time: the loudness for the wave and a half-rate mono copy for playing. */
    private class Acc(val pcmTmp: File, var rate: Int, expectedMs: Long) {
        val out = BufferedOutputStream(FileOutputStream(pcmTmp), 1 shl 16)
        val pcmBuf = ByteArray(16384)
        var pb = 0
        var pAcc = 0
        var pFr = 0
        var levels = FloatArray(if (expectedMs > 0) (expectedMs / Wave.STEP_MS).toInt() + 200 else 200_000)
        var step = 0
        var carry = 0.0
        var carryFrames = 0
        var framesPerStep = (rate * Wave.STEP_MS / 1000).coerceAtLeast(1)

        fun changeRate(r: Int) { rate = r; framesPerStep = (r * Wave.STEP_MS / 1000).coerceAtLeast(1) }

        /** One frame of sound, already reduced to one 16-bit value (the loudest channel of that frame). */
        fun frame(m: Int) {
            val s = m / 32768.0
            carry += s * s
            carryFrames++
            if (carryFrames >= framesPerStep) {
                if (step >= levels.size) levels = levels.copyOf(levels.size * 2)
                levels[step++] = sqrt(carry / carryFrames).toFloat()
                carry = 0.0
                carryFrames = 0
            }
            pAcc += m
            pFr++
            if (pFr == 2) {
                val v = pAcc / 2
                pcmBuf[pb++] = (v and 0xFF).toByte()
                pcmBuf[pb++] = ((v shr 8) and 0xFF).toByte()
                if (pb >= pcmBuf.size) { out.write(pcmBuf, 0, pb); pb = 0 }
                pAcc = 0; pFr = 0
            }
        }

        fun finish(): Wave {
            if (carryFrames > 0) {
                if (step >= levels.size) levels = levels.copyOf(levels.size + 1)
                levels[step++] = sqrt(carry / carryFrames).toFloat()
            }
            if (pb > 0) { out.write(pcmBuf, 0, pb); pb = 0 }
            out.flush()
            out.close()
            return Wave(step * Wave.STEP_MS.toLong(), levels.copyOf(step))
        }
    }

    /** Of the channels of one frame, the value that is loudest (so a voice on one side, or in opposite phase, never cancels out). */
    private fun loudest(a: Int, b: Int) = if (kotlin.math.abs(b) > kotlin.math.abs(a)) b else a

    private fun readFully(ins: InputStream, buf: ByteArray, off: Int, len: Int): Int {
        var n = 0
        while (n < len) {
            val r = ins.read(buf, off + n, len - n)
            if (r < 0) break
            n += r
        }
        return n
    }

    private fun le32(b: ByteArray, o: Int): Long =
        ((b[o].toLong() and 0xFF) or ((b[o + 1].toLong() and 0xFF) shl 8) or ((b[o + 2].toLong() and 0xFF) shl 16) or ((b[o + 3].toLong() and 0xFF) shl 24))
    private fun le16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    /**
     * A .wav file is plain sound, so it is read directly (no decoder in between): nothing can be skipped or turned to silence.
     * Handles 8, 16, 24 and 32-bit whole numbers and 32/64-bit decimal numbers, any number of channels, and a wrong size in the header.
     * Returns null if the file is not a wav this reader understands (then the normal decoder is used).
     */
    private fun readWav(ctx: Context, uri: Uri, pcmTmp: File, progress: (Float) -> Unit, cancelled: () -> Boolean): Pair<Wave, Int>? {
        val ins = ctx.contentResolver.openInputStream(uri) ?: return null
        var acc: Acc? = null
        var ok = false
        try {
            ins.buffered(1 shl 16).use { input ->
                val h = ByteArray(12)
                if (readFully(input, h, 0, 12) < 12) return null
                val riff = String(h, 0, 4, Charsets.ISO_8859_1)
                if ((riff != "RIFF") || String(h, 8, 4, Charsets.ISO_8859_1) != "WAVE") return null
                var tag = 0; var channels = 0; var rate = 0; var align = 0; var bits = 0
                var haveFmt = false
                var dataSize = -1L
                val ch = ByteArray(8)
                while (true) {
                    if (readFully(input, ch, 0, 8) < 8) return null
                    val id = String(ch, 0, 4, Charsets.ISO_8859_1)
                    val size = le32(ch, 4)
                    if (id == "fmt ") {
                        val n = size.toInt().coerceIn(16, 4096)
                        val f = ByteArray(n)
                        if (readFully(input, f, 0, n) < n) return null
                        tag = le16(f, 0); channels = le16(f, 2); rate = le32(f, 4).toInt(); align = le16(f, 12); bits = le16(f, 14)
                        if (tag == 0xFFFE && n >= 26) tag = le16(f, 24)
                        haveFmt = true
                        val rest = size - n + (size and 1L)
                        if (rest > 0) input.skip(rest)
                    } else if (id == "data") {
                        dataSize = size
                        break
                    } else {
                        var left = size + (size and 1L)
                        while (left > 0) { val k = input.skip(left); if (k <= 0) { if (input.read() < 0) return null else left-- } else left -= k }
                    }
                }
                if (!haveFmt || channels < 1 || rate < 4000 || align < 1) return null
                val bytesPer = bits / 8
                val supported = (tag == 1 && (bits == 8 || bits == 16 || bits == 24 || bits == 32)) || (tag == 3 && (bits == 32 || bits == 64))
                if (!supported || bytesPer * channels > align) return null
                val knownBytes = if (dataSize in 1..0xFFFFFFF0L) dataSize else -1L
                val a = Acc(pcmTmp, rate, if (knownBytes > 0) knownBytes / align * 1000L / rate else 0L)
                acc = a
                val buf = ByteArray(align * 8192)
                var done = 0L
                var lastReport = 0L
                var leftOver = 0
                while (true) {
                    if (cancelled()) return null
                    val want = if (knownBytes > 0) minOf((buf.size - leftOver).toLong(), knownBytes - done).toInt() else buf.size - leftOver
                    if (want <= 0) break
                    val got = readFully(input, buf, leftOver, want)
                    if (got <= 0) break
                    done += got
                    val total = leftOver + got
                    val frames = total / align
                    var o = 0
                    for (fr in 0 until frames) {
                        var best = 0
                        for (c in 0 until channels) {
                            val p = o + c * bytesPer
                            val v: Int = when {
                                tag == 1 && bits == 8 -> ((buf[p].toInt() and 0xFF) - 128) shl 8
                                tag == 1 && bits == 16 -> (buf[p].toInt() and 0xFF) or (buf[p + 1].toInt() shl 8)
                                tag == 1 && bits == 24 -> (buf[p + 1].toInt() and 0xFF) or (buf[p + 2].toInt() shl 8)
                                tag == 1 -> (buf[p + 2].toInt() and 0xFF) or (buf[p + 3].toInt() shl 8)
                                bits == 32 -> (java.lang.Float.intBitsToFloat((buf[p].toInt() and 0xFF) or ((buf[p + 1].toInt() and 0xFF) shl 8) or ((buf[p + 2].toInt() and 0xFF) shl 16) or (buf[p + 3].toInt() shl 24)) * 32767f).coerceIn(-32768f, 32767f).toInt()
                                else -> {
                                    var bitsL = 0L
                                    for (k in 7 downTo 0) bitsL = (bitsL shl 8) or (buf[p + k].toLong() and 0xFF)
                                    (java.lang.Double.longBitsToDouble(bitsL) * 32767.0).coerceIn(-32768.0, 32767.0).toInt()
                                }
                            }
                            best = if (c == 0) v else loudest(best, v)
                        }
                        a.frame(best)
                        o += align
                    }
                    leftOver = total - frames * align
                    if (leftOver > 0) System.arraycopy(buf, frames * align, buf, 0, leftOver)
                    val now = System.nanoTime()
                    if (knownBytes > 0 && now - lastReport > 200_000_000L) { lastReport = now; progress((done.toFloat() / knownBytes).coerceIn(0f, 1f)) }
                }
                val wave = a.finish()
                acc = null
                ok = true
                return Pair(wave, rate)
            }
        } catch (e: Exception) {
            return null
        } finally {
            if (!ok) { try { acc?.out?.close() } catch (e: Exception) { } }
        }
        return null
    }

    /**
     * Listens through the whole file once. Wav files are read directly; other kinds go through the decoder.
     * Returns null if cancelled or the file has no sound. The result is remembered, so opening the same file again is instant
     * (and if the file is replaced under the same name, it is read again).
     */
    fun analyze(ctx: Context, uri: Uri, work: File, progress: (Float) -> Unit, cancelled: () -> Boolean): Wave? {
        // remembered readings of older app versions are not used any more
        work.listFiles()?.forEach { f ->
            val n = f.name
            if (n.startsWith("wave_") || n.startsWith("pcm_") || n.startsWith("words_pcm_")) try { f.delete() } catch (e: Exception) { }
        }
        val hash = keyOf(uri)
        val cacheFile = File(work, "wave2_$hash.bin")
        val sigFile = File(work, "wave2_$hash.sig")
        val pcmFile = File(work, "pcm2_$hash.raw")
        val rateFile = File(work, "pcm2_$hash.rate")
        val pcmTmp = File(work, "pcm2_$hash.${System.nanoTime()}.tmp")
        val sig = signature(ctx, uri)
        val oldSig = try { if (sigFile.exists()) sigFile.readText() else null } catch (e: Exception) { null }
        if (oldSig != null && oldSig != sig) forget(work, uri)
        if (pcmFile.exists() && rateFile.exists() && sigFile.exists()) readCache(cacheFile)?.let { return it }
        var finishedOk = false
        // 1) a wav file: read it directly
        val direct = readWav(ctx, uri, pcmTmp, progress, cancelled)
        if (direct != null) {
            try {
                if (pcmTmp.renameTo(pcmFile)) try { rateFile.writeText((direct.second / 2).toString()) } catch (e: Exception) { }
                writeCache(cacheFile, direct.first)
                try { sigFile.writeText(sig) } catch (e: Exception) { }
                finishedOk = true
            } finally { if (!finishedOk) pcmTmp.delete() }
            return direct.first
        }
        pcmTmp.delete()
        if (cancelled()) return null
        // 2) any other kind of file: through the decoder
        var acc: Acc? = null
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
            var channels = inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val totalUs = if (inFormat.containsKey(MediaFormat.KEY_DURATION)) inFormat.getLong(MediaFormat.KEY_DURATION) else 0L
            val codec = MediaCodec.createDecoderByType(inFormat.getString(MediaFormat.KEY_MIME)!!)
            dec = codec
            codec.configure(inFormat, null, null, 0)
            codec.start()
            val a = Acc(pcmTmp, inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE), totalUs / 1000L)
            acc = a
            var encoding = 2 // 2 = 16-bit, 3 = 8-bit, 4 = decimal numbers
            val info = MediaCodec.BufferInfo()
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
                // take everything the decoder has ready, not just one piece
                var wait = 5_000L
                while (!finished) {
                    val ob = codec.dequeueOutputBuffer(info, wait)
                    wait = 0L
                    if (ob == MediaCodec.INFO_TRY_AGAIN_LATER) break
                    if (ob == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val f = codec.outputFormat
                        a.changeRate(f.getInteger(MediaFormat.KEY_SAMPLE_RATE))
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        encoding = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else 2
                    } else if (ob >= 0) {
                        if (info.size > 0) {
                            val data = codec.getOutputBuffer(ob)!!
                            data.position(info.offset)
                            data.limit(info.offset + info.size)
                            data.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                            when (encoding) {
                                4 -> {
                                    val fb = data.asFloatBuffer()
                                    val frames = fb.remaining() / channels
                                    for (fr in 0 until frames) {
                                        var best = 0
                                        for (c in 0 until channels) {
                                            val v = (fb.get(fr * channels + c) * 32767f).coerceIn(-32768f, 32767f).toInt()
                                            best = if (c == 0) v else loudest(best, v)
                                        }
                                        a.frame(best)
                                    }
                                }
                                3 -> {
                                    val frames = data.remaining() / channels
                                    for (fr in 0 until frames) {
                                        var best = 0
                                        for (c in 0 until channels) {
                                            val v = ((data.get(data.position() + fr * channels + c).toInt() and 0xFF) - 128) shl 8
                                            best = if (c == 0) v else loudest(best, v)
                                        }
                                        a.frame(best)
                                    }
                                }
                                else -> {
                                    val sb = data.asShortBuffer()
                                    val frames = sb.remaining() / channels
                                    for (fr in 0 until frames) {
                                        var best = 0
                                        for (c in 0 until channels) {
                                            val v = sb.get(fr * channels + c).toInt()
                                            best = if (c == 0) v else loudest(best, v)
                                        }
                                        a.frame(best)
                                    }
                                }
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
            }
            val rateNow = a.rate
            val wave = a.finish()
            acc = null
            if (pcmTmp.renameTo(pcmFile)) {
                try { rateFile.writeText((rateNow / 2).toString()) } catch (e: Exception) { }
            }
            writeCache(cacheFile, wave)
            try { sigFile.writeText(sig) } catch (e: Exception) { }
            finishedOk = true
            return wave
        } finally {
            try { acc?.out?.close() } catch (e: Exception) { }
            if (!finishedOk) pcmTmp.delete()
            try { dec?.stop() } catch (e: Exception) { }
            try { dec?.release() } catch (e: Exception) { }
            ex.release()
        }
    }

    /** The sound made by [analyze] for playing in the studio: the file and its sample rate. */
    fun pcmFor(work: File, uri: Uri): Pair<File, Int>? {
        val hash = keyOf(uri)
        val f = File(work, "pcm2_$hash.raw")
        val r = File(work, "pcm2_$hash.rate")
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
