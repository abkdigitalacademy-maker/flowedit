package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Takes the background out of a picture: by colour (tap) or with an erase and a restore brush. Works on a copy and returns it. */
object CutOut {
    private fun copyOf(b: Bitmap): Bitmap {
        val c = b.copy(Bitmap.Config.ARGB_8888, true)
        c.setHasAlpha(true)
        return c
    }

    private fun near(a: Int, b: Int, tol: Int): Boolean {
        if ((a ushr 24) < 16) return true   // already see-through: the fill may pass through
        val dr = abs(((a shr 16) and 255) - ((b shr 16) and 255))
        val dg = abs(((a shr 8) and 255) - ((b shr 8) and 255))
        val db = abs((a and 255) - (b and 255))
        return max(dr, max(dg, db)) <= tol
    }

    /**
     * Removes the colour at each seed point (x, y in pixels). [connected] true = only the area that touches the seed,
     * false = that colour everywhere. [tol] 0..255 how different a colour may be. [soft] 0..4 pixels of soft edge.
     */
    fun removeColour(src: Bitmap, seeds: List<Pair<Int, Int>>, tol: Int, connected: Boolean, soft: Int): Bitmap {
        val out = copyOf(src)
        val w = out.width
        val h = out.height
        val px = IntArray(w * h)
        out.getPixels(px, 0, w, 0, 0, w, h)
        val gone = BooleanArray(w * h)
        val stack = IntArray(w * h)
        for ((sx, sy) in seeds) {
            val x0 = sx.coerceIn(0, w - 1)
            val y0 = sy.coerceIn(0, h - 1)
            val ref = px[y0 * w + x0]
            if ((ref ushr 24) < 16 && connected) { /* seed on a see-through spot: nothing to do from here */ }
            if (!connected) {
                for (i in px.indices) if (!gone[i] && near(px[i], ref, tol)) gone[i] = true
                continue
            }
            if (gone[y0 * w + x0]) continue
            var sp = 0
            stack[sp++] = y0 * w + x0
            gone[y0 * w + x0] = true
            while (sp > 0) {
                val i = stack[--sp]
                val x = i % w
                val y = i / w
                if (x > 0) { val j = i - 1; if (!gone[j] && near(px[j], ref, tol)) { gone[j] = true; stack[sp++] = j } }
                if (x < w - 1) { val j = i + 1; if (!gone[j] && near(px[j], ref, tol)) { gone[j] = true; stack[sp++] = j } }
                if (y > 0) { val j = i - w; if (!gone[j] && near(px[j], ref, tol)) { gone[j] = true; stack[sp++] = j } }
                if (y < h - 1) { val j = i + w; if (!gone[j] && near(px[j], ref, tol)) { gone[j] = true; stack[sp++] = j } }
            }
        }
        // a soft edge: the kept pixels near the removed area fade a little (box count with an integral image)
        if (soft > 0) {
            val iw = w + 1
            val sum = IntArray(iw * (h + 1))
            for (y in 0 until h) {
                var row = 0
                for (x in 0 until w) {
                    if (gone[y * w + x]) row++
                    sum[(y + 1) * iw + (x + 1)] = sum[y * iw + (x + 1)] + row
                }
            }
            val r = soft
            for (y in 0 until h) for (x in 0 until w) {
                val i = y * w + x
                if (gone[i]) continue
                val xa = max(0, x - r); val xb = min(w, x + r + 1)
                val ya = max(0, y - r); val yb = min(h, y + r + 1)
                val n = sum[yb * iw + xb] - sum[ya * iw + xb] - sum[yb * iw + xa] + sum[ya * iw + xa]
                if (n == 0) continue
                val area = (xb - xa) * (yb - ya)
                val keep = 1f - n.toFloat() / area * 1.4f
                val a = ((px[i] ushr 24) * keep.coerceIn(0.1f, 1f)).toInt()
                px[i] = (a shl 24) or (px[i] and 0xFFFFFF)
            }
        }
        for (i in px.indices) if (gone[i]) px[i] = 0
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    /** Removes the colour at the four corners (the plain background around a picture). */
    fun removeCorners(src: Bitmap, tol: Int, soft: Int): Bitmap {
        val w = src.width
        val h = src.height
        return removeColour(src, listOf(0 to 0, w - 1 to 0, 0 to h - 1, w - 1 to h - 1), tol, true, soft)
    }

    /** Draws a stroke of the brush: [erase] true makes it see-through, false brings the [original] back. Points are pixels. */
    fun brush(src: Bitmap, original: Bitmap?, points: List<Pair<Float, Float>>, radius: Float, erase: Boolean): Bitmap {
        val out = copyOf(src)
        if (points.isEmpty()) return out
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = max(2f, radius * 2f)
        if (erase) {
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        } else {
            val o = original ?: return out
            p.shader = BitmapShader(o, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
        }
        if (points.size == 1) {
            val f = Paint(p)
            f.style = Paint.Style.FILL
            c.drawCircle(points[0].first, points[0].second, radius, f)
        } else {
            val path = Path()
            path.moveTo(points[0].first, points[0].second)
            for (k in 1 until points.size) path.lineTo(points[k].first, points[k].second)
            c.drawPath(path, p)
        }
        return out
    }
}
