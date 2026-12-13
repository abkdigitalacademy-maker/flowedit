package com.loloapps.flowedit

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.File
import java.io.RandomAccessFile

/**
 * Plays the voice-over in the Scene Studio from the same decoded samples the wave and the pauses were made from,
 * so the orange line and the sound can never disagree (a phone's normal player can be seconds off on some files).
 * The file holds 16-bit mono samples at [rate]. The position is counted in frames really played.
 */
class PcmPlayer(private val file: File, private val rate: Int) {
    private val totalFrames = file.length() / 2L
    val durationMs: Long get() = totalFrames * 1000L / rate

    @Volatile private var track: AudioTrack? = null
    @Volatile private var gen = 0
    @Volatile private var startFrame = 0L
    @Volatile private var playing = false
    private var boost = 1f
    private var enhancer: android.media.audiofx.LoudnessEnhancer? = null

    val isPlaying: Boolean get() = playing

    /** The voice-over boost of the project: up to 1 is a volume, above 1 is made louder with the loudness enhancer. */
    fun setBoost(b: Float) {
        boost = b
        applyBoost()
    }

    private fun applyBoost() {
        val t = track ?: return
        try {
            val v = boost.coerceAtMost(1f)
            t.setVolume(v)
            if (boost > 1f) {
                if (enhancer == null) enhancer = android.media.audiofx.LoudnessEnhancer(t.audioSessionId)
                enhancer?.setTargetGain((2000f * kotlin.math.log10(boost)).toInt())
                enhancer?.enabled = true
            } else enhancer?.enabled = false
        } catch (e: Throwable) { }
    }

    fun positionMs(): Long {
        val t = track
        val frames = if (playing && t != null) {
            startFrame + try { t.playbackHeadPosition.toLong() and 0xFFFFFFFFL } catch (e: Exception) { 0L }
        } else startFrame
        return frames.coerceIn(0L, totalFrames) * 1000L / rate
    }

    fun start() {
        if (playing) return
        if (startFrame >= totalFrames) startFrame = 0L
        open(startFrame)
    }

    fun pause() {
        if (!playing) return
        val ms = positionMs()
        close()
        startFrame = (ms * rate / 1000L).coerceIn(0L, totalFrames)
    }

    fun seekTo(ms: Long) {
        val f = (ms.coerceAtLeast(0L) * rate / 1000L).coerceIn(0L, totalFrames)
        if (playing) { close(); open(f) } else startFrame = f
    }

    fun release() = close()

    private fun open(from: Long) {
        val myGen = ++gen
        startFrame = from
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(minBuf, rate / 4 * 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        playing = true
        applyBoost()
        t.play()
        val th = Thread { feed(t, from, myGen) }
        th.isDaemon = true
        th.start()
    }

    private fun close() {
        gen++
        playing = false
        val t = track
        track = null
        try { enhancer?.release() } catch (e: Throwable) { }
        enhancer = null
        try { t?.pause() } catch (e: Exception) { }
        try { t?.flush() } catch (e: Exception) { }
        try { t?.release() } catch (e: Exception) { }
    }

    private fun feed(t: AudioTrack, from: Long, myGen: Int) {
        try {
            RandomAccessFile(file, "r").use { f ->
                f.seek(from * 2L)
                val buf = ByteArray(4096)
                while (gen == myGen) {
                    val n = f.read(buf)
                    if (n <= 0) break
                    var off = 0
                    while (off < n && gen == myGen) {
                        val w = t.write(buf, off, n - off)
                        if (w < 0) return
                        off += w
                    }
                }
            }
        } catch (e: Exception) { }
    }
}
