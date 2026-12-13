package com.loloapps.flowedit.render

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Turns the voice-over (any common audio file) into a small AAC audio file, cut to the part we need. */
object AudioExport {
    /** Returns false if it was cancelled. */
    fun run(
        ctx: Context, uri: Uri, startUs: Long, endUs: Long,
        pcmFile: File, outFile: File,
        progress: (Float) -> Unit, cancelled: () -> Boolean
    ): Boolean {
        val format = decodeToPcm(ctx, uri, startUs, endUs, pcmFile, { progress(it * 0.5f) }, cancelled) ?: return false
        return encodeAac(pcmFile, format.first, format.second, outFile, { progress(0.5f + it * 0.5f) }, cancelled)
    }

    /** Writes raw 16-bit sound to [pcm]. Returns (sampleRate, channels). */
    internal fun decodeToPcm(
        ctx: Context, uri: Uri, startUs: Long, endUs: Long, pcm: File,
        progress: (Float) -> Unit, cancelled: () -> Boolean
    ): Pair<Int, Int>? {
        val ex = MediaExtractor()
        var dec: MediaCodec? = null
        try {
            ex.setDataSource(ctx, uri, null)
            var track = -1
            for (i in 0 until ex.trackCount) {
                val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) { track = i; break }
            }
            check(track >= 0) { "The voice-over file has no sound in it." }
            ex.selectTrack(track)
            val inFormat = ex.getTrackFormat(track)
            var rate = inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val codec = MediaCodec.createDecoderByType(inFormat.getString(MediaFormat.KEY_MIME)!!)
            dec = codec
            codec.configure(inFormat, null, null, 0)
            codec.start()
            // No jumping into the file: for many MP3s a jump lands in a slightly wrong place, more wrong the further in it goes.
            // Instead the file is decoded from its start and the sound is counted sample by sample, so every part starts exactly right.
            var decodedFrames = 0L
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var finished = false
            val span = (endUs - startUs).coerceAtLeast(1L)
            FileOutputStream(pcm).use { out ->
                while (!finished) {
                    if (cancelled()) return null
                    if (!inputDone) {
                        val ib = codec.dequeueInputBuffer(5_000)
                        if (ib >= 0) {
                            val buf = codec.getInputBuffer(ib)!!
                            val n = ex.readSampleData(buf, 0)
                            if (n < 0 || ex.sampleTime > endUs + 1_000_000L) {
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
                        channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else if (ob >= 0) {
                        if (info.size > 0) {
                            val frameBytes = 2 * channels
                            val data = codec.getOutputBuffer(ob)!!
                            var frames = info.size / frameBytes
                            val t0 = decodedFrames * 1_000_000L / rate
                            decodedFrames += frames
                            var skip = 0
                            if (t0 < startUs) skip = (((startUs - t0) * rate) / 1_000_000L).toInt().coerceIn(0, frames)
                            val t1 = t0 + frames * 1_000_000L / rate
                            if (t1 > endUs) frames = (((endUs - t0) * rate) / 1_000_000L).toInt().coerceIn(0, frames)
                            val bytes = ((frames - skip) * frameBytes).coerceAtLeast(0)
                            if (bytes > 0) {
                                val arr = ByteArray(bytes)
                                data.position(info.offset + skip * frameBytes)
                                data.get(arr)
                                out.write(arr)
                            }
                            progress(((t0 - startUs).toFloat() / span).coerceIn(0f, 1f))
                        }
                        codec.releaseOutputBuffer(ob, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || decodedFrames * 1_000_000L / rate >= endUs) finished = true
                    }
                }
            }
            return Pair(rate, channels)
        } finally {
            try { dec?.stop() } catch (e: Exception) { }
            try { dec?.release() } catch (e: Exception) { }
            ex.release()
        }
    }

    internal fun encodeAac(
        pcm: File, rate: Int, channels: Int, out: File,
        progress: (Float) -> Unit, cancelled: () -> Boolean
    ): Boolean {
        val ch = minOf(channels, 2)
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, ch).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, if (ch == 1) 96_000 else 160_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32768)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var mux: MediaMuxer? = null
        var started = false
        try {
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            enc.start()
            val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            mux = muxer
            var track = -1
            val info = MediaCodec.BufferInfo()
            val chunk = ByteArray(8192)
            val total = pcm.length().coerceAtLeast(1L)
            var fed = 0L
            var eos = false
            var done = false
            FileInputStream(pcm).use { input ->
                while (!done) {
                    if (cancelled()) return false
                    if (!eos) {
                        val ib = enc.dequeueInputBuffer(5_000)
                        if (ib >= 0) {
                            val buf = enc.getInputBuffer(ib)!!
                            buf.clear()
                            val n = input.read(chunk, 0, minOf(chunk.size, buf.remaining()))
                            if (n <= 0) {
                                enc.queueInputBuffer(ib, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                eos = true
                            } else {
                                buf.put(chunk, 0, n)
                                val pts = fed * 1_000_000L / (rate.toLong() * channels * 2)
                                enc.queueInputBuffer(ib, 0, n, pts, 0)
                                fed += n
                                progress((fed.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                    val ob = enc.dequeueOutputBuffer(info, 5_000)
                    if (ob == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        track = muxer.addTrack(enc.outputFormat)
                        muxer.start()
                        started = true
                    } else if (ob >= 0) {
                        val data = enc.getOutputBuffer(ob)!!
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                        if (info.size > 0 && started) {
                            data.position(info.offset)
                            data.limit(info.offset + info.size)
                            muxer.writeSampleData(track, data, info)
                        }
                        enc.releaseOutputBuffer(ob, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) done = true
                    }
                }
            }
            return true
        } finally {
            try { enc.stop() } catch (e: Exception) { }
            try { enc.release() } catch (e: Exception) { }
            try { if (started) mux?.stop() } catch (e: Exception) { }
            try { mux?.release() } catch (e: Exception) { }
        }
    }
}
