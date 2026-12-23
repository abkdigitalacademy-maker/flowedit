package com.loloapps.flowedit.render

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.loloapps.flowedit.Picture
import com.loloapps.flowedit.Project
import com.loloapps.flowedit.VideoFrames
import com.loloapps.flowedit.SoundEvent
import com.loloapps.flowedit.SoundRef
import com.loloapps.flowedit.Wave
import com.loloapps.flowedit.soundEvents
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.log10

/**
 * Lets you hear the video while you edit: the voice-over (with its boost), the music (ducked under the voice)
 * and every transition, scene and pop sound at the right moment. It follows the playhead.
 */
class LiveAudio(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val ui = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var musicPlayer: MediaPlayer? = null
    private var musicTrack: AudioTrack? = null
    private var musicSource: String? = null
    private var musicReady = false
    private var enhancer: LoudnessEnhancer? = null
    private var enhancedPlayer: MediaPlayer? = null
    private var lastBoost = -1f
    private val playing = ArrayList<Any>()
    private var events: List<SoundEvent> = emptyList()
    private var eventsFor: Project? = null
    private var lastPos = 0L
    private var running = false
    private var env = 1f
    private var lastWarm = 0L
    private var building = false
    private var released = false
    private var clipPlayer: MediaPlayer? = null
    private var clipKey: String? = null
    private var clipReady = false
    private var clipEnv = 1f
    private var clipSyncAt = 0L
    private var clipForceSeek = false

    /** Call about 25 times a second. [voice] is the voice-over player (the app already starts and stops it). */
    fun tick(p: Project, pos: Long, isPlaying: Boolean, wave: Wave?, voice: MediaPlayer?) {
        if (released) return
        if (!isPlaying) {
            if (running) { pauseAll(); running = false }
            return
        }
        applyVoice(voice, p.audio.voiceBoost)
        if (!running) {
            running = true
            lastPos = pos - 1
            syncMusic(pos)
        }
        if (abs(pos - lastPos) > 400L) { lastPos = pos; syncMusic(pos); clipForceSeek = true }
        ensureMusic(p, pos)
        // music ducks while the voice-over speaks
        val talking = wave != null && pos < p.voiceMs && wave.peak((pos - 30L).coerceAtLeast(0L), pos + 30L) > 0.012f
        val target = if (p.audio.duck && talking) 0.22f else 1f
        env += (target - env) * (if (target < env) 0.35f else 0.08f)
        setMusicVolume(p.audio.musicVolume * env)
        try { syncClip(p, pos, talking) } catch (e: Throwable) { }

        if (eventsFor !== p && !building) {
            // worked out in the background: making looped sounds can take a while and must never freeze the screen
            building = true
            val snap = p
            worker.execute {
                val ev = try { if (snap.scenes.isEmpty()) emptyList() else snap.soundEvents(0, snap.scenes.lastIndex) } catch (e: Throwable) { emptyList() }
                ui.post { events = ev; eventsFor = snap; building = false }
            }
        }
        var i = lowerBound(lastPos + 1)
        while (i < events.size && events[i].atMs <= pos) {
            play(events[i])
            i++
        }
        lastPos = pos
        // make the sounds of the next seconds ready, so nothing stutters
        val now = System.currentTimeMillis()
        if (now - lastWarm > 1000L) {
            lastWarm = now
            val ids = ArrayList<String>()
            var j = lowerBound(pos)
            while (j < events.size && events[j].atMs <= pos + 12_000L) {
                val s = events[j].source
                if (s.startsWith(SoundRef.PREFIX)) {
                    val id = s.removePrefix(SoundRef.PREFIX)
                    if (BuiltinSounds.peek(id) == null && id !in ids) ids.add(id)
                }
                j++
            }
            if (ids.isNotEmpty()) worker.execute { for (id in ids) try { BuiltinSounds.make(id) } catch (e: Throwable) { } }
        }
    }

    private fun lowerBound(ms: Long): Int {
        var lo = 0
        var hi = events.size
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (events[mid].atMs < ms) lo = mid + 1 else hi = mid
        }
        return lo
    }

    // ------------------------------------------------------------ voice

    private fun applyVoice(mp: MediaPlayer?, boost: Float) {
        if (mp == null) return
        if (mp === enhancedPlayer && boost == lastBoost) return
        try {
            val v = boost.coerceAtMost(1f)
            mp.setVolume(v, v)
            if (mp !== enhancedPlayer) {
                try { enhancer?.release() } catch (e: Exception) { }
                enhancer = try { LoudnessEnhancer(mp.audioSessionId) } catch (e: Throwable) { null }
                enhancedPlayer = mp
            }
            val e = enhancer
            if (e != null) {
                if (boost > 1f) {
                    e.setTargetGain((2000f * log10(boost)).toInt())
                    e.setEnabled(true)
                } else e.setEnabled(false)
            }
            lastBoost = boost
        } catch (e: Throwable) { }
    }

    // ------------------------------------------------------------ the own sound of a video clip

    private fun syncClip(p: Project, pos: Long, talking: Boolean) {
        var pic: Picture? = null
        var sceneStart = 0L
        var key: String? = null
        if (p.settings.clipSound) {
            val sc = p.scenes.firstOrNull { pos >= it.startMs && pos < it.endMs }
            val pc = sc?.picture
            if (sc != null && pc != null && pc.video && !pc.mute && !pc.reverse && pc.speed == 1f) {
                pic = pc; sceneStart = sc.startMs; key = pc.uri + "@" + sc.startMs
            }
        }
        if (key != clipKey) {
            stopClip()
            clipKey = key
            if (pic != null) {
                val m = MediaPlayer()
                m.setDataSource(ctx, Uri.parse(pic.uri))
                val startAt = pic.startMs
                val from = sceneStart
                m.setOnPreparedListener { mp ->
                    if (clipPlayer === mp && running) {
                        clipReady = true
                        try { mp.seekTo((startAt + (lastPos - from)).coerceAtLeast(0L).toInt()); mp.start() } catch (e: Exception) { }
                    }
                }
                clipPlayer = m
                clipReady = false
                m.prepareAsync()
            }
            return
        }
        val m = clipPlayer ?: return
        val pc = pic ?: return
        if (!clipReady) return
        val local = pos - sceneStart
        if (local > VideoFrames.playedMs(pc)) {
            try { if (m.isPlaying) m.pause() } catch (e: Exception) { }
            return
        }
        val expected = (pc.startMs + local).coerceAtLeast(0L)
        val now = System.currentTimeMillis()
        if (clipForceSeek || now - clipSyncAt > 1500L) {
            clipSyncAt = now
            try {
                if (clipForceSeek || abs(m.currentPosition - expected) > 400L) m.seekTo(expected.toInt())
                if (!m.isPlaying) m.start()
            } catch (e: Exception) { }
            clipForceSeek = false
        }
        // lowered while the voice-over speaks
        val target = if (talking) 0.3f else 1f
        clipEnv += (target - clipEnv) * (if (target < clipEnv) 0.35f else 0.08f)
        try { m.setVolume(clipEnv, clipEnv) } catch (e: Exception) { }
    }

    private fun stopClip() {
        try { clipPlayer?.release() } catch (e: Exception) { }
        clipPlayer = null
        clipReady = false
        clipKey = null
    }

    // ------------------------------------------------------------ music

    private fun ensureMusic(p: Project, pos: Long) {
        val src = p.audio.music?.source
        if (src == musicSource && (musicPlayer != null || musicTrack != null || src == null)) return
        if (src == musicSource) return
        stopMusic()
        musicSource = src
        musicReady = false
        if (src == null) return
        try {
            if (src.startsWith(SoundRef.PREFIX)) {
                val data = BuiltinSounds.make(src.removePrefix(SoundRef.PREFIX))
                val t = newTrack(data)
                t.setLoopPoints(0, data.size / 2, -1)
                musicTrack = t
                musicReady = true
                t.play()
            } else {
                val m = MediaPlayer()
                m.setDataSource(ctx, Uri.parse(src))
                m.isLooping = true
                m.setOnPreparedListener { mp ->
                    if (musicPlayer === mp && running) {
                        musicReady = true
                        try { mp.seekTo((lastPos % mp.duration.coerceAtLeast(1)).toInt()); mp.start() } catch (e: Exception) { }
                    }
                }
                musicPlayer = m
                m.prepareAsync()
            }
        } catch (e: Throwable) { stopMusic() }
    }

    private fun syncMusic(pos: Long) {
        try {
            val m = musicPlayer
            if (m != null && musicReady) {
                m.seekTo((pos % m.duration.coerceAtLeast(1)).toInt())
                if (!m.isPlaying) m.start()
            }
            val t = musicTrack
            if (t != null && musicReady) {
                val frames = (BuiltinSounds.peek((musicSource ?: "").removePrefix(SoundRef.PREFIX))?.size ?: 2) / 2
                t.pause()
                t.setPlaybackHeadPosition(((pos * BuiltinSounds.RATE / 1000L) % frames.coerceAtLeast(1)).toInt())
                t.play()
            }
        } catch (e: Throwable) { }
    }

    private fun setMusicVolume(v: Float) {
        val x = v.coerceIn(0f, 1f)
        try { musicPlayer?.setVolume(x, x) } catch (e: Exception) { }
        try { musicTrack?.setVolume(x) } catch (e: Exception) { }
    }

    private fun stopMusic() {
        try { musicPlayer?.release() } catch (e: Exception) { }
        try { musicTrack?.release() } catch (e: Exception) { }
        musicPlayer = null
        musicTrack = null
        musicReady = false
    }

    // ------------------------------------------------------------ little sounds

    private fun newTrack(data: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(BuiltinSounds.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
            )
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(data, 0, data.size)
        return t
    }

    private fun play(e: SoundEvent) {
        if (playing.size >= 10) return
        val vol = e.volume.coerceIn(0f, 1f)
        try {
            if (e.source.startsWith(SoundRef.PREFIX)) {
                val full = BuiltinSounds.peek(e.source.removePrefix(SoundRef.PREFIX)) ?: run {
                    worker.execute { try { BuiltinSounds.make(e.source.removePrefix(SoundRef.PREFIX)) } catch (x: Throwable) { } }
                    return
                }
                val skip = (e.offsetMs * BuiltinSounds.RATE / 1000L).toInt() * 2
                val data = if (skip > 0 && skip < full.size) full.copyOfRange(skip, full.size) else full
                val t = newTrack(data)
                t.setVolume(vol)
                t.play()
                playing.add(t)
                var ms = data.size / 2 * 1000L / BuiltinSounds.RATE + 200L
                if (e.maxMs in 1 until ms) ms = e.maxMs
                main.postDelayed({ try { t.release() } catch (x: Exception) { }; playing.remove(t) }, ms)
            } else {
                val m = MediaPlayer()
                m.setDataSource(ctx, Uri.parse(e.source))
                m.setVolume(vol, vol)
                m.setOnPreparedListener { if (e.offsetMs > 0L) it.seekTo(e.offsetMs.toInt()); it.start() }
                if (e.maxMs > 0L) main.postDelayed({ try { m.release() } catch (x: Exception) { }; playing.remove(m) }, e.maxMs)
                m.setOnCompletionListener { try { it.release() } catch (x: Exception) { }; playing.remove(it) }
                playing.add(m)
                m.prepareAsync()
            }
        } catch (x: Throwable) { }
    }

    private fun pauseAll() {
        stopClip()
        try { musicPlayer?.pause() } catch (e: Exception) { }
        try { musicTrack?.pause() } catch (e: Exception) { }
        main.removeCallbacksAndMessages(null)
        for (x in ArrayList(playing)) {
            try { if (x is AudioTrack) x.release() else if (x is MediaPlayer) x.release() } catch (e: Exception) { }
        }
        playing.clear()
    }

    fun release() {
        released = true
        pauseAll()
        stopMusic()
        try { enhancer?.release() } catch (e: Exception) { }
        enhancer = null
        worker.shutdown()
    }
}
