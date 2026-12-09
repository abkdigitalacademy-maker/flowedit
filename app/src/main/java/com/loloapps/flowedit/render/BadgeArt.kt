package com.loloapps.flowedit.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/** Draws the part label / title as a picture: coloured text with a black outline so it reads on any background. */
object BadgeArt {
    fun text(text: String, maxWidth: Int, sizePx: Float, colour: Int): Bitmap {
        val pad = (sizePx * 0.25f).toInt() + 2
        fun paint(stroke: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePx
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
            if (stroke) { style = Paint.Style.STROKE; strokeWidth = sizePx * 0.16f; strokeJoin = Paint.Join.ROUND; color = 0xFF000000.toInt() }
            else { style = Paint.Style.FILL; color = colour }
        }
        val inner = (maxWidth - pad * 2).coerceAtLeast(10)
        val outline = StaticLayout.Builder.obtain(text, 0, text.length, paint(true), inner).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        val fill = StaticLayout.Builder.obtain(text, 0, text.length, paint(false), inner).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        var w = 1
        for (l in 0 until fill.lineCount) w = maxOf(w, Math.ceil(fill.getLineWidth(l).toDouble()).toInt())
        val bw = w + pad * 2
        val bh = fill.height + pad * 2
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.translate((bw - inner) / 2f, pad.toFloat())
        outline.draw(c)
        fill.draw(c)
        return bmp
    }
}
