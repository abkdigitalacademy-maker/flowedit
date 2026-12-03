package com.loloapps.flowedit.render

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import com.loloapps.flowedit.SoundRef

/** Plays a sound once so the user can hear it before choosing it. */
object SoundPreview {
    private var player: MediaPlayer? = null
    private var track: AudioTrack? = null

    fun stop() {
        try { player?.release() } catch (e: Exception) { }
        try { track?.release() } catch (e: Exception) { }
        player = null
        track = null
    }

    fun play(ctx: Context, source: String) {
        stop()
        try {
            if (source.startsWith(SoundRef.PREFIX)) {
                val data = BuiltinSounds.make(source.removePrefix(SoundRef.PREFIX))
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
                t.play()
                track = t
            } else {
                val m = MediaPlayer()
                m.setDataSource(ctx, Uri.parse(source))
                m.setOnPreparedListener { it.start() }
                m.setOnCompletionListener { it.release(); if (player === it) player = null }
                m.prepareAsync()
                player = m
            }
        } catch (e: Exception) {
            stop()
        }
    }
}
