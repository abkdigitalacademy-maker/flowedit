package com.loloapps.flowedit.render

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.provider.MediaStore
import com.loloapps.flowedit.RenderRequest
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportCancelled : Exception("Cancelled")

/** Builds the finished video file from a [RenderRequest]. Runs for a while, so call it from a background thread. */
object VideoExport {
    fun run(ctx: Context, req: RenderRequest, progress: (Float, String) -> Unit, cancelled: () -> Boolean, nameSuffix: String = ""): Uri {
        require(req.scenes.isNotEmpty()) { "There are no scenes to render." }
        val startMs = req.scenes.first().startMs
        val endMs = req.scenes.last().endMs
        val tmpVideo = File(ctx.cacheDir, "part_video.mp4")
        val tmpPcm = File(ctx.cacheDir, "part_voice.pcm")
        val tmpAudio = File(ctx.cacheDir, "part_voice.m4a")
        listOf(tmpVideo, tmpPcm, tmpAudio).forEach { it.delete() }
        try {
            val hasAudio = AudioMix.hasSound(req)
            if (hasAudio) {
                progress(0f, "Preparing the sound")
                val ok = AudioMix.run(ctx, req, ctx.cacheDir, tmpAudio, { progress(it * 0.1f, "Preparing the sound") }, cancelled)
                if (!ok) throw ExportCancelled()
            }
            drawVideo(ctx, req, tmpVideo, { p -> progress(0.1f + p * 0.8f, "Making the pictures into video") }, cancelled)
            progress(0.92f, "Putting picture and sound together")
            return saveToGallery(ctx, tmpVideo, if (hasAudio) tmpAudio else null, nameSuffix)
        } finally {
            listOf(tmpVideo, tmpPcm, tmpAudio).forEach { it.delete() }
        }
    }

    private fun drawVideo(ctx: Context, req: RenderRequest, out: File, progress: (Float) -> Unit, cancelled: () -> Boolean) {
        val w = req.width and 1.inv()
        val h = req.height and 1.inv()
        val fps = req.fps
        val startMs = req.scenes.first().startMs
        val totalMs = req.scenes.last().endMs - startMs
        val frames = Math.ceil(totalMs * fps / 1000.0).toLong().coerceAtLeast(1L)

        // "sharp" gives the encoder about 70% more data per picture, so thin lines and small text stay clear
        val bitrate = if (req.sharp) (w.toLong() * h * fps * 0.2).toInt().coerceIn(4_000_000, 28_000_000)
            else (w.toLong() * h * fps * 0.12).toInt().coerceIn(2_000_000, 16_000_000)
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (req.sharp) {
                try {
                    setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                } catch (e: Exception) { }
            }
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var target: EglTarget? = null
        var composer: FrameComposer? = null
        var mux: MediaMuxer? = null
        var started = false
        try {
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = enc.createInputSurface()
            enc.start()
            target = EglTarget(surface)
            val painter = QuadPainter()
            composer = FrameComposer(ctx, req.copy(width = w, height = h), painter)
            mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val info = MediaCodec.BufferInfo()
            var track = -1

            fun drain(endOfStream: Boolean) {
                var idle = 0
                while (true) {
                    val i = enc.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
                    if (i == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) return
                        if (++idle > 1000) throw IllegalStateException("The video encoder stopped answering.")
                        continue
                    }
                    if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        track = mux!!.addTrack(enc.outputFormat)
                        mux!!.start()
                        started = true
                        continue
                    }
                    if (i < 0) continue
                    val data = enc.getOutputBuffer(i)!!
                    if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                    if (info.size > 0 && started) {
                        data.position(info.offset)
                        data.limit(info.offset + info.size)
                        mux!!.writeSampleData(track, data, info)
                    }
                    enc.releaseOutputBuffer(i, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                }
            }

            for (n in 0 until frames) {
                if (cancelled()) throw ExportCancelled()
                val t = startMs + n * 1000L / fps
                composer.draw(t)
                target.present(n * 1_000_000_000L / fps)
                drain(false)
                if (n % 4L == 0L) progress(n.toFloat() / frames)
            }
            enc.signalEndOfInputStream()
            drain(true)
            progress(1f)
        } finally {
            try { composer?.release() } catch (e: Exception) { }
            try { target?.release() } catch (e: Exception) { }
            try { enc.stop() } catch (e: Exception) { }
            try { enc.release() } catch (e: Exception) { }
            try { if (started) mux?.stop() } catch (e: Exception) { }
            try { mux?.release() } catch (e: Exception) { }
        }
    }

    /** Joins the picture file and the sound file into one video in Movies/FlowEdit. */
    private fun saveToGallery(ctx: Context, video: File, audio: File?, suffix: String): Uri {
        val name = "FlowEdit_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + suffix + ".mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/FlowEdit")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("I could not create the video file in your gallery.")
        try {
            val vEx = MediaExtractor()
            val aEx = if (audio != null) MediaExtractor() else null
            var mux: MediaMuxer? = null
            var started = false
            try {
                vEx.setDataSource(video.path)
                vEx.selectTrack(0)
                aEx?.setDataSource(audio!!.path)
                aEx?.selectTrack(0)
                resolver.openFileDescriptor(uri, "rw")!!.use { pfd ->
                    mux = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    val vt = mux!!.addTrack(vEx.getTrackFormat(0))
                    val at = if (aEx != null) mux!!.addTrack(aEx.getTrackFormat(0)) else -1
                    mux!!.start()
                    started = true
                    val buf = ByteBuffer.allocate(4 * 1024 * 1024)
                    val info = MediaCodec.BufferInfo()
                    while (true) {
                        val vTime = vEx.sampleTime
                        val aTime = aEx?.sampleTime ?: -1L
                        if (vTime < 0 && aTime < 0) break
                        val useVideo = vTime >= 0 && (aTime < 0 || vTime <= aTime)
                        val ex = if (useVideo) vEx else aEx!!
                        val trackIndex = if (useVideo) vt else at
                        buf.clear()
                        val size = ex.readSampleData(buf, 0)
                        if (size < 0) {
                            ex.advance()
                            continue
                        }
                        info.set(0, size, ex.sampleTime, if ((ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                        mux!!.writeSampleData(trackIndex, buf, info)
                        ex.advance()
                    }
                    mux!!.stop()
                    started = false
                }
            } finally {
                try { if (started) mux?.stop() } catch (e: Exception) { }
                try { mux?.release() } catch (e: Exception) { }
                vEx.release()
                aEx?.release()
            }
            val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            return uri
        } catch (e: Throwable) {
            try { resolver.delete(uri, null, null) } catch (x: Exception) { }
            throw e
        }
    }
}
