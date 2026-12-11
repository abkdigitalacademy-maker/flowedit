package com.loloapps.flowedit.render

import android.content.Context
import android.net.Uri
import com.loloapps.flowedit.RenderRequest
import com.loloapps.flowedit.SoundRef
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Builds the whole sound track: voice-over, music (ducked under the voice), and all the little sounds.
 * Everything is brought to 44100 Hz stereo first, then mixed block by block, then squeezed into AAC.
 */
object AudioMix {
    const val RATE = 44100

    /** True if the request has any sound at all. */
    fun hasSound(req: RenderRequest) = req.voiceUri != null || req.audio.musicSource != null || req.audio.events.isNotEmpty() || req.audio.clips.isNotEmpty()

    /** Returns false if it was cancelled. */
    fun run(ctx: Context, req: RenderRequest, work: File, out: File, progress: (Float) -> Unit, cancelled: () -> Boolean): Boolean {
        val startMs = req.scenes.first().startMs
        val endMs = req.scenes.last().endMs
        val total = ((endMs - startMs) * RATE / 1000L).coerceAtLeast(1L)
        val plan = req.audio
        val temps = ArrayList<File>()
        fun temp(name: String): File = File(work, name).also { temps.add(it); it.delete() }
        try {
            // ---- voice
            var voice: PcmFile? = null
            if (req.voiceUri != null) {
                val raw = temp("mix_voice_raw.pcm")
                val fmt = AudioExport.decodeToPcm(ctx, Uri.parse(req.voiceUri), startMs * 1000L, endMs * 1000L, raw, { progress(it * 0.2f) }, cancelled)
                    ?: return false
                val norm = temp("mix_voice.pcm")
                if (!normalize(raw, fmt.first, fmt.second, norm, cancelled)) return false
                raw.delete()
                voice = PcmFile(norm)
            }
            // ---- music
            var music: PcmFile? = null
            if (plan.musicSource != null && !plan.musicSource.startsWith(SoundRef.PREFIX)) {
                val raw = temp("mix_music_raw.pcm")
                val fmt = try {
                    AudioExport.decodeToPcm(ctx, Uri.parse(plan.musicSource), 0L, (endMs - startMs) * 1000L, raw, { progress(0.2f + it * 0.15f) }, cancelled)
                } catch (e: Exception) {
                    null
                }
                if (cancelled()) return false
                if (fmt != null) {
                    val norm = temp("mix_music.pcm")
                    if (!normalize(raw, fmt.first, fmt.second, norm, cancelled)) return false
                    music = PcmFile(norm)
                }
                raw.delete()
            }
            // ---- the own sound of video clips
            val clipSounds = ArrayList<Triple<Long, ShortArray, Float>>()
            for (c in plan.clips) {
                if (cancelled()) return false
                val raw = temp("mix_clip_raw.pcm")
                val fmt = try {
                    AudioExport.decodeToPcm(ctx, Uri.parse(c.uri), c.srcStartMs * 1000L, (c.srcStartMs + c.durMs) * 1000L, raw, { }, cancelled)
                } catch (e: Exception) {
                    null
                }
                if (cancelled()) return false
                if (fmt == null) { raw.delete(); continue }
                val norm = temp("mix_clip.pcm")
                if (!normalize(raw, fmt.first, fmt.second, norm, cancelled)) return false
                raw.delete()
                val bytes = norm.readBytes()
                norm.delete()
                val arr = ShortArray(bytes.size / 2)
                for (k in arr.indices) arr[k] = ((bytes[k * 2].toInt() and 0xFF) or (bytes[k * 2 + 1].toInt() shl 8)).toShort()
                clipSounds.add(Triple((c.atMs - startMs) * RATE / 1000L, arr, 1f))
            }
            // ---- little sounds
            val samples = HashMap<String, ShortArray?>()
            for (ev in plan.events) {
                if (samples.containsKey(ev.source)) continue
                samples[ev.source] = loadSound(ctx, ev.source, work, temps, cancelled)
                if (cancelled()) return false
            }
            progress(0.4f)
            // ---- mix
            val mixFile = temp("mix_final.pcm")
            val events = plan.events
                .filter { samples[it.source] != null }
                .map { Triple((it.atMs - startMs) * RATE / 1000L, faded(trimmed(skipped(samples[it.source]!!, it.offsetMs), it.maxMs), it.fadeInMs, it.fadeOutMs), it.volume) }
                .filter { it.first + it.second.size / 2 > 0 && it.first < total }
                .sortedBy { it.first }
            BufferedOutputStream(FileOutputStream(mixFile), 1 shl 16).use { sink ->
                mixAll(total, plan.voiceBoost, voice, music, plan.musicVolume, plan.duck, events, clipSounds.sortedBy { it.first }, sink, { progress(0.4f + it * 0.4f) }, cancelled)
            }
            voice?.close()
            music?.close()
            if (cancelled()) return false
            return AudioExport.encodeAac(mixFile, RATE, 2, out, { progress(0.8f + it * 0.2f) }, cancelled)
        } finally {
            temps.forEach { it.delete() }
        }
    }

    /** The stereo sound without its first [ms] milliseconds. */
    private fun skipped(s: ShortArray, ms: Long): ShortArray {
        if (ms <= 0L) return s
        val from = (ms * RATE / 1000L).toInt() * 2
        return if (from >= s.size) ShortArray(0) else s.copyOfRange(from, s.size)
    }

    /** A copy of a stereo sound that rises over [inMs] and falls over [outMs] (0 = no fade). */
    private fun faded(s: ShortArray, inMs: Long, outMs: Long): ShortArray {
        if (inMs <= 0L && outMs <= 0L) return s
        val frames = s.size / 2
        val out = s.copyOf()
        val fi = (inMs * RATE / 1000L).toInt().coerceIn(0, frames)
        val fo = (outMs * RATE / 1000L).toInt().coerceIn(0, frames)
        for (k in 0 until fi) {
            val g = k.toFloat() / fi
            out[k * 2] = (out[k * 2] * g).toInt().toShort()
            out[k * 2 + 1] = (out[k * 2 + 1] * g).toInt().toShort()
        }
        for (k in 0 until fo) {
            val g = k.toFloat() / fo
            val i = (frames - 1 - k) * 2
            out[i] = (out[i] * g).toInt().toShort()
            out[i + 1] = (out[i + 1] * g).toInt().toShort()
        }
        return out
    }

    /** Cuts a stereo sound after [maxMs] (0 = keep all) with a short fade so there is no click. */
    private fun trimmed(s: ShortArray, maxMs: Long): ShortArray {
        if (maxMs <= 0L) return s
        val frames = (maxMs * RATE / 1000L).toInt().coerceAtLeast(1)
        if (frames * 2 >= s.size) return s
        val out = s.copyOf(frames * 2)
        val fade = minOf(frames, RATE.toInt() / 50)
        for (k in 0 until fade) {
            val g = k.toFloat() / fade
            val i = (frames - 1 - k) * 2
            out[i] = (out[i] * (1f - g)).toInt().toShort()
            out[i + 1] = (out[i + 1] * (1f - g)).toInt().toShort()
        }
        return out
    }

    private fun loadSound(ctx: Context, source: String, work: File, temps: MutableList<File>, cancelled: () -> Boolean): ShortArray? {
        if (source.startsWith(SoundRef.PREFIX)) return BuiltinSounds.make(source.removePrefix(SoundRef.PREFIX))
        return try {
            val raw = File(work, "mix_snd_raw.pcm").also { temps.add(it); it.delete() }
            val fmt = AudioExport.decodeToPcm(ctx, Uri.parse(source), 0L, 20_000_000L, raw, { }, cancelled) ?: return null
            val norm = File(work, "mix_snd.pcm").also { temps.add(it); it.delete() }
            if (!normalize(raw, fmt.first, fmt.second, norm, cancelled)) return null
            val bytes = norm.readBytes()
            val out = ShortArray(bytes.size / 2)
            for (i in out.indices) out[i] = ((bytes[i * 2].toInt() and 0xFF) or (bytes[i * 2 + 1].toInt() shl 8)).toShort()
            raw.delete(); norm.delete()
            out
        } catch (e: Exception) {
            null
        }
    }

    // ---------------------------------------------------------------- bringing sound to one format

    private class FrameReader(file: File, private val channels: Int) {
        private val input = FileInputStream(file)
        private val frameBytes = 2 * channels
        private val buf = ByteArray((1 shl 16) / frameBytes * frameBytes)
        private var have = 0
        private var at = 0
        var l = 0
        var r = 0

        private fun refill(): Boolean {
            var n = 0
            while (n < buf.size) {
                val k = input.read(buf, n, buf.size - n)
                if (k <= 0) break
                n += k
            }
            have = n - n % frameBytes
            at = 0
            return have > 0
        }

        fun next(): Boolean {
            if (at >= have && !refill()) return false
            l = ((buf[at].toInt() and 0xFF) or (buf[at + 1].toInt() shl 8)).toShort().toInt()
            r = if (channels >= 2) ((buf[at + 2].toInt() and 0xFF) or (buf[at + 3].toInt() shl 8)).toShort().toInt() else l
            at += frameBytes
            return true
        }

        fun close() = input.close()
    }

    /** Writes [src] (any rate, 1 or more channels) as 44100 Hz stereo into [dst]. Returns false if cancelled. */
    private fun normalize(src: File, rate: Int, channels: Int, dst: File, cancelled: () -> Boolean): Boolean {
        val rd = FrameReader(src, channels.coerceAtLeast(1))
        try {
            BufferedOutputStream(FileOutputStream(dst), 1 shl 16).use { out ->
                if (!rd.next()) return true
                var aL = rd.l; var aR = rd.r
                var hasB = rd.next()
                var bL = if (hasB) rd.l else aL
                var bR = if (hasB) rd.r else aR
                val step = rate.toDouble() / RATE
                var pos = 0.0
                var idx = 0L
                var count = 0L
                while (true) {
                    val f = (pos - idx).toFloat()
                    val l = (aL + (bL - aL) * f).toInt().coerceIn(-32768, 32767)
                    val r = (aR + (bR - aR) * f).toInt().coerceIn(-32768, 32767)
                    out.write(l and 0xFF); out.write((l shr 8) and 0xFF)
                    out.write(r and 0xFF); out.write((r shr 8) and 0xFF)
                    pos += step
                    while (pos >= idx + 1) {
                        if (!hasB) return true
                        aL = bL; aR = bR; idx++
                        hasB = rd.next()
                        if (hasB) { bL = rd.l; bR = rd.r } else { bL = aL; bR = aR }
                    }
                    if ((++count and 0xFFFFL) == 0L && cancelled()) return false
                }
            }
        } finally {
            rd.close()
        }
    }

    /** A 44100 Hz stereo file that can be read at any frame. */
    private class PcmFile(file: File) {
        private val raf = RandomAccessFile(file, "r")
        val frames: Long = file.length() / 4
        private val bytes = ByteArray(8192 * 4)

        /** Fills [dst] (left, right, left, right...) with [count] frames from [start]. Missing parts become silence. */
        fun read(start: Long, count: Int, dst: ShortArray) {
            java.util.Arrays.fill(dst, 0, count * 2, 0)
            if (start < 0 || start >= frames) return
            val n = minOf(count.toLong(), frames - start).toInt()
            raf.seek(start * 4)
            var done = 0
            while (done < n) {
                val want = minOf(n - done, 8192)
                raf.readFully(bytes, 0, want * 4)
                for (i in 0 until want * 2) {
                    dst[(done * 2) + i] = ((bytes[i * 2].toInt() and 0xFF) or (bytes[i * 2 + 1].toInt() shl 8)).toShort()
                }
                done += want
            }
        }

        fun close() = raf.close()
    }

    private fun soft(x: Float): Float {
        val a = abs(x)
        if (a <= 0.85f) return x
        val y = 0.85f + 0.15f * tanh(((a - 0.85f) / 0.15f).toDouble()).toFloat()
        return if (x < 0f) -y else y
    }

    private fun mixAll(
        total: Long, boost: Float, voice: PcmFile?, music: PcmFile?, musicVol: Float, duck: Boolean,
        events: List<Triple<Long, ShortArray, Float>>, clips: List<Triple<Long, ShortArray, Float>>, sink: BufferedOutputStream,
        progress: (Float) -> Unit, cancelled: () -> Boolean
    ) {
        val block = 2048
        val vbuf = ShortArray(block * 2)
        val mbuf = ShortArray(block * 2)
        val acc = FloatArray(block * 2)
        var env = 1f
        var prevEnv = 1f
        var clipEnv = 1f
        var prevClip = 1f
        val fadeIn = (0.5 * RATE).toLong()
        val fadeOut = (1.5 * RATE).toLong()
        var f0 = 0L
        while (f0 < total) {
            if (cancelled()) return
            val n = minOf(block.toLong(), total - f0).toInt()
            java.util.Arrays.fill(acc, 0f)
            // voice, and how loud it is right now
            var energy = 0.0
            if (voice != null) {
                voice.read(f0, n, vbuf)
                for (i in 0 until n * 2) {
                    val s = vbuf[i] / 32768f
                    energy += (s * s).toDouble()
                    acc[i] += s * boost
                }
            }
            val talking = sqrt(energy / (n * 2)) > 0.008
            val target = if (duck && talking) 0.22f else 1f
            val clipTarget = if (voice != null && talking) 0.3f else 1f
            prevClip = clipEnv
            clipEnv += (clipTarget - clipEnv) * (if (clipTarget < clipEnv) 0.4f else 0.06f)
            prevEnv = env
            env += (target - env) * (if (target < env) 0.4f else 0.06f)
            // music
            if (music != null && music.frames > 0) {
                var got = 0
                val tmp = ShortArray(n * 2)
                while (got < n) {
                    val at = (f0 + got) % music.frames
                    val take = minOf((n - got).toLong(), music.frames - at).toInt()
                    val part = ShortArray(take * 2)
                    music.read(at, take, part)
                    System.arraycopy(part, 0, tmp, got * 2, take * 2)
                    got += take
                }
                for (i in 0 until n) {
                    val frame = f0 + i
                    val duckGain = prevEnv + (env - prevEnv) * i / n
                    val fade = minOf(1f, (frame + 1).toFloat() / fadeIn, (total - frame).toFloat() / fadeOut)
                    val g = musicVol * duckGain * fade.coerceAtLeast(0f)
                    acc[i * 2] += tmp[i * 2] / 32768f * g
                    acc[i * 2 + 1] += tmp[i * 2 + 1] / 32768f * g
                }
            }
            // the own sound of video clips: lowered while the voice-over speaks
            for (ev in clips) {
                if (ev.first >= f0 + n) break
                val len = ev.second.size / 2
                if (ev.first + len <= f0) continue
                val from = maxOf(ev.first, f0)
                val to = minOf(ev.first + len, f0 + n)
                for (fr in from until to) {
                    val src = ((fr - ev.first) * 2).toInt()
                    val dst = ((fr - f0) * 2).toInt()
                    val g = (prevClip + (clipEnv - prevClip) * (fr - f0) / n) * ev.third
                    acc[dst] += ev.second[src] / 32768f * g
                    acc[dst + 1] += ev.second[src + 1] / 32768f * g
                }
            }
            // little sounds
            for (ev in events) {
                if (ev.first >= f0 + n) break
                val len = ev.second.size / 2
                if (ev.first + len <= f0) continue
                val from = maxOf(ev.first, f0)
                val to = minOf(ev.first + len, f0 + n)
                for (fr in from until to) {
                    val src = ((fr - ev.first) * 2).toInt()
                    val dst = ((fr - f0) * 2).toInt()
                    acc[dst] += ev.second[src] / 32768f * ev.third
                    acc[dst + 1] += ev.second[src + 1] / 32768f * ev.third
                }
            }
            for (i in 0 until n * 2) {
                val v = (soft(acc[i]) * 32767f).toInt().coerceIn(-32768, 32767)
                sink.write(v and 0xFF)
                sink.write((v shr 8) and 0xFF)
            }
            f0 += n
            progress((f0.toFloat() / total).coerceIn(0f, 1f))
        }
    }
}
