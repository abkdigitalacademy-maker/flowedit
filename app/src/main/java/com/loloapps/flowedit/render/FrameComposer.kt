package com.loloapps.flowedit.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.loloapps.flowedit.RenderRequest
import com.loloapps.flowedit.TransitionType
import com.loloapps.flowedit.ZoomMode

/** Works out what every single frame of the video looks like. */
class FrameComposer(private val ctx: Context, private val req: RenderRequest, private val painter: QuadPainter) {
    private class Tex(val id: Int, val w: Int, val h: Int)

    private val scenes = req.scenes
    private val cache = HashMap<Int, Tex?>()
    private val frameAspect = req.width.toFloat() / req.height

    fun release() {
        cache.values.forEach { it?.let { t -> painter.delete(t.id) } }
        cache.clear()
    }

    private fun texture(i: Int): Tex? {
        if (cache.containsKey(i)) return cache[i]
        val t = load(i)
        cache[i] = t
        return t
    }

    private fun load(i: Int): Tex? {
        val uri = scenes[i].pictureUri ?: return null
        return try {
            val target = maxOf(req.width, req.height)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= target) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp: Bitmap = ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val longSide = maxOf(bmp.width, bmp.height)
            if (longSide > 2048) {
                val k = 2048f / longSide
                val scaled = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true)
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            val tex = Tex(painter.upload(bmp), bmp.width, bmp.height)
            bmp.recycle()
            tex
        } catch (e: Throwable) {
            null
        }
    }

    /** How long the change into scene [i] lasts. Zero means a plain cut. */
    private fun changeLength(i: Int): Long {
        if (i <= 0) return 0L
        val s = scenes[i]
        if (s.transition == TransitionType.CUT || s.transitionMs <= 0) return 0L
        return minOf(s.transitionMs.toLong(), scenes[i - 1].durationMs, s.durationMs)
    }

    private fun sceneAt(t: Long): Int {
        var lo = 0
        var hi = scenes.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (scenes[mid].startMs <= t) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun smooth(p: Float): Float {
        val x = p.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    private fun zoomAt(i: Int, f: Float): Float = when (req.zoom) {
        ZoomMode.NONE -> 1f
        ZoomMode.IN -> 1f + 0.12f * f
        ZoomMode.OUT -> 1.12f - 0.12f * f
        ZoomMode.ALTERNATE -> if (i % 2 == 0) 1f + 0.12f * f else 1.12f - 0.12f * f
    }

    private fun drawScene(i: Int, t: Long, alpha: Float, dx: Float = 0f, dy: Float = 0f, extra: Float = 1f) {
        val tex = texture(i) ?: return
        val s = scenes[i]
        val f = ((t - s.startMs).toFloat() / s.durationMs).coerceIn(0f, 1f)
        val z = zoomAt(i, f) * extra
        val imageAspect = tex.w.toFloat() / tex.h
        // Fill the whole frame, cutting off whatever sticks out.
        val sx = if (imageAspect > frameAspect) imageAspect / frameAspect else 1f
        val sy = if (imageAspect > frameAspect) 1f else frameAspect / imageAspect
        painter.draw(tex.id, sx * z, sy * z, dx, dy, alpha)
    }

    fun draw(t: Long) {
        painter.viewport(req.width, req.height)
        painter.clear()
        val s = sceneAt(t)
        val last = scenes.lastIndex
        var done = false
        if (s > 0) {
            val d = changeLength(s)
            if (d > 0 && t < scenes[s].startMs + d / 2) {
                val p = smooth((t - (scenes[s].startMs - d / 2)).toFloat() / d)
                blend(s - 1, s, p, scenes[s].transition, t)
                done = true
            }
        }
        if (!done && s < last) {
            val d = changeLength(s + 1)
            if (d > 0 && t >= scenes[s].endMs - d / 2) {
                val p = smooth((t - (scenes[s].endMs - d / 2)).toFloat() / d)
                blend(s, s + 1, p, scenes[s + 1].transition, t)
                done = true
            }
        }
        if (!done) drawScene(s, t, 1f)
        // Only the neighbours are kept in memory.
        val drop = cache.keys.filter { it < s - 1 || it > s + 1 }
        for (k in drop) {
            cache[k]?.let { painter.delete(it.id) }
            cache.remove(k)
        }
    }

    private fun blend(from: Int, to: Int, p: Float, type: TransitionType, t: Long) {
        when (type) {
            TransitionType.FADE -> {
                drawScene(from, t, 1f)
                drawScene(to, t, p)
            }
            TransitionType.SLIDE_LEFT -> {
                drawScene(from, t, 1f, dx = -2f * p)
                drawScene(to, t, 1f, dx = 2f - 2f * p)
            }
            TransitionType.SLIDE_UP -> {
                drawScene(from, t, 1f, dy = 2f * p)
                drawScene(to, t, 1f, dy = -2f + 2f * p)
            }
            TransitionType.ZOOM -> {
                drawScene(from, t, 1f)
                drawScene(to, t, p, extra = 1.35f - 0.35f * p)
            }
            TransitionType.CUT -> drawScene(if (p < 0.5f) from else to, t, 1f)
        }
    }
}
