package com.loloapps.flowedit

import android.content.Context
import android.net.Uri
import com.loloapps.flowedit.render.AudioExport
import java.io.File
import java.io.FileInputStream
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
    /** Listens through the whole file once. Returns null if cancelled or the file has no sound. */
    fun analyze(ctx: Context, uri: Uri, work: File, progress: (Float) -> Unit, cancelled: () -> Boolean): Wave? {
        val pcm = File(work, "studio_wave.pcm")
        pcm.delete()
        try {
            val fmt = AudioExport.decodeToPcm(ctx, uri, 0L, 21_600_000_000L, pcm, { progress(it * 0.0f) }, cancelled) ?: return null
            val rate = fmt.first
            val channels = fmt.second.coerceAtLeast(1)
            val frameBytes = 2 * channels
            val framesPerStep = (rate * Wave.STEP_MS / 1000).coerceAtLeast(1)
            val totalFrames = pcm.length() / frameBytes
            val steps = ((totalFrames + framesPerStep - 1) / framesPerStep).toInt()
            val level = FloatArray(steps)
            val buf = ByteArray(framesPerStep * frameBytes * 64)
            var step = 0
            FileInputStream(pcm).use { input ->
                var carry = 0.0
                var carryFrames = 0
                while (true) {
                    if (cancelled()) return null
                    val n = input.read(buf)
                    if (n <= 0) break
                    val frames = n / frameBytes
                    for (f in 0 until frames) {
                        val o = f * frameBytes
                        val s = ((buf[o].toInt() and 0xFF) or (buf[o + 1].toInt() shl 8)).toShort() / 32768.0
                        carry += s * s
                        carryFrames++
                        if (carryFrames >= framesPerStep) {
                            if (step < steps) level[step++] = sqrt(carry / carryFrames).toFloat()
                            carry = 0.0
                            carryFrames = 0
                        }
                    }
                    progress(1f)
                }
                if (carryFrames > 0 && step < steps) level[step++] = sqrt(carry / carryFrames).toFloat()
            }
            return Wave(totalFrames * 1000L / rate, level)
        } finally {
            pcm.delete()
        }
    }
}
