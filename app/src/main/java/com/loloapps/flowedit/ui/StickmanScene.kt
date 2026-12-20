package com.loloapps.flowedit.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * The small sample scene behind effect previews: a stickman (white round head, orange spiky hair, brown t-shirt,
 * black trousers) in a dim room with a window, a moon and a floor lamp. Drawn by the app, so no picture file is needed.
 */
object StickmanScene {
    private var cached: ImageBitmap? = null

    fun image(): ImageBitmap {
        cached?.let { return it }
        val img = draw().asImageBitmap()
        cached = img
        return img
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; this.color = color }

    private fun line(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = w; this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    private fun draw(): Bitmap {
        val w = 640
        val h = 360
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // wall and floor
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, 0f, 290f, 0xFF2A3350.toInt(), 0xFF171C2E.toInt(), Shader.TileMode.CLAMP) })
        c.drawRect(0f, 290f, w.toFloat(), h.toFloat(), Paint().apply { shader = LinearGradient(0f, 290f, 0f, h.toFloat(), 0xFF4B3A2E.toInt(), 0xFF2A2019.toInt(), Shader.TileMode.CLAMP) })
        // window with moon
        c.drawRoundRect(RectF(54f, 44f, 196f, 196f), 6f, 6f, fill(0xFF5D4A3A.toInt()))
        c.drawRect(62f, 52f, 188f, 188f, fill(0xFF14213D.toInt()))
        c.drawCircle(112f, 96f, 20f, fill(0xFFF5F1D0.toInt()))
        c.drawCircle(120f, 90f, 17f, fill(0xFF14213D.toInt()).apply { alpha = 90 })
        c.drawLine(125f, 52f, 125f, 188f, line(0xFF5D4A3A.toInt(), 5f))
        c.drawLine(62f, 120f, 188f, 120f, line(0xFF5D4A3A.toInt(), 5f))
        // floor lamp
        c.drawLine(548f, 150f, 548f, 300f, line(0xFF3B3B3B.toInt(), 6f))
        c.drawOval(RectF(522f, 292f, 574f, 306f), fill(0xFF3B3B3B.toInt()))
        c.drawPath(Path().apply { moveTo(516f, 112f); lineTo(580f, 112f); lineTo(568f, 152f); lineTo(528f, 152f); close() }, fill(0xFFE9CFA0.toInt()))
        // legs (black trousers) and shoes
        c.drawRoundRect(RectF(296f, 246f, 320f, 312f), 8f, 8f, fill(0xFF15151A.toInt()))
        c.drawRoundRect(RectF(322f, 246f, 346f, 312f), 8f, 8f, fill(0xFF15151A.toInt()))
        c.drawOval(RectF(290f, 306f, 322f, 322f), fill(0xFFEDEDED.toInt()))
        c.drawOval(RectF(320f, 306f, 352f, 322f), fill(0xFFEDEDED.toInt()))
        // arms (white, drawn before the shirt)
        c.drawLine(284f, 180f, 262f, 246f, line(0xFF4A4A52.toInt(), 17f))
        c.drawLine(284f, 180f, 262f, 246f, line(0xFFF4F4F4.toInt(), 13f))
        c.drawLine(356f, 180f, 380f, 244f, line(0xFF4A4A52.toInt(), 17f))
        c.drawLine(356f, 180f, 380f, 244f, line(0xFFF4F4F4.toInt(), 13f))
        // brown t-shirt
        val shirt = Path().apply {
            moveTo(278f, 166f); lineTo(362f, 166f); lineTo(372f, 196f); lineTo(352f, 202f)
            lineTo(352f, 256f); lineTo(288f, 256f); lineTo(288f, 202f); lineTo(268f, 196f); close()
        }
        c.drawPath(shirt, fill(0xFF8D6E58.toInt()))
        c.drawPath(shirt, line(0xFF4E3A2C.toInt(), 3f))
        // neck and round white head
        c.drawRect(311f, 150f, 329f, 170f, fill(0xFFE6E6E6.toInt()))
        c.drawCircle(320f, 112f, 46f, fill(0xFF4A4A52.toInt()))
        c.drawCircle(320f, 112f, 43f, fill(0xFFF8F8F8.toInt()))
        // orange spiky hair
        val hair = Path().apply {
            moveTo(276f, 106f); lineTo(272f, 70f); lineTo(292f, 84f); lineTo(296f, 52f); lineTo(314f, 76f)
            lineTo(322f, 44f); lineTo(334f, 76f); lineTo(352f, 54f); lineTo(350f, 86f); lineTo(370f, 72f)
            lineTo(364f, 106f); lineTo(346f, 88f); lineTo(320f, 94f); lineTo(294f, 88f); close()
        }
        c.drawPath(hair, fill(0xFFFFA726.toInt()))
        c.drawPath(hair, line(0xFFC77700.toInt(), 3f))
        // simple face
        c.drawCircle(305f, 116f, 4.5f, fill(0xFF222222.toInt()))
        c.drawCircle(335f, 116f, 4.5f, fill(0xFF222222.toInt()))
        c.drawArc(RectF(306f, 118f, 334f, 140f), 20f, 140f, false, line(0xFF222222.toInt(), 3f))
        return bmp
    }
}
