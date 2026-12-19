package com.loloapps.flowedit

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.loloapps.flowedit.StickerArt.burst
import com.loloapps.flowedit.StickerArt.fillP
import com.loloapps.flowedit.StickerArt.gloss
import com.loloapps.flowedit.StickerArt.heartPath
import com.loloapps.flowedit.StickerArt.lineP
import com.loloapps.flowedit.StickerArt.shine
import com.loloapps.flowedit.StickerArt.star4
import com.loloapps.flowedit.StickerBank.fit
import com.loloapps.flowedit.StickerBank.glow
import com.loloapps.flowedit.StickerBank.hz
import com.loloapps.flowedit.StickerBank.rad
import com.loloapps.flowedit.StickerBank.roundRect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Second part of the sticker bank: chat and notifications, video and audio, and visual effects. */
object StickerBank2 {
    val items = ArrayList<StickerArt.Def>()

    private fun add(id: Int, cat: String, name: String, keys: String, live: Int = 0, frames: Int = 1, fps: Float = 0f, art: (Canvas, Int) -> Unit) {
        items.add(StickerArt.Def(id, "", name, live, frames, fps, cat, keys, art))
    }

    private val WHITE = Color.WHITE
    private val INK = 0xFF263238.toInt()
    private val GREY = 0xFF546E7A.toInt()

    private fun bubblePath(l: Float, t: Float, r: Float, b: Float, left: Boolean): Path {
        val p = roundRect(l, t, r, b, 36f)
        val tx = if (left) l + 56f else r - 56f
        val tri = Path().apply {
            moveTo(tx - 24f, b - 8f); lineTo(tx + (if (left) -22f else 22f), b + 40f); lineTo(tx + 26f, b - 8f); close()
        }
        p.op(tri, Path.Op.UNION)
        return p
    }

    private fun bubble(c: Canvas, top: Int, bot: Int, edge: Int, l: Float = 16f, t: Float = 28f, r: Float = 240f, b: Float = 176f, left: Boolean = true) {
        gloss(c, bubblePath(l, t, r, b, left), top, bot, edge, 7f)
    }

    private fun badge(c: Canvas, cx: Float, cy: Float, r: Float, text: String) {
        c.drawCircle(cx, cy, r, fillP().apply { color = 0xFFE53935.toInt() })
        c.drawCircle(cx, cy, r, lineP(WHITE, 6f))
        fit(c, text, cx, cy, r * 1.3f, WHITE, r * 1.4f)
    }

    private fun envelope(c: Canvas) {
        gloss(c, roundRect(20f, 60f, 236f, 200f, 18f), WHITE, 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt(), 7f)
        val flap = Path().apply { moveTo(26f, 70f); lineTo(128f, 140f); lineTo(230f, 70f) }
        c.drawPath(flap, lineP(0xFF78909C.toInt(), 7f))
    }

    private fun planePath() = Path().apply { moveTo(16f, 122f); lineTo(240f, 22f); lineTo(178f, 234f); lineTo(128f, 158f); close() }

    private fun coneArcs(c: Canvas, cx: Float, cy: Float, n: Int, color: Int) {
        for (k in 0 until n) {
            val r = 30f + k * 28f
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -40f, 80f, false, lineP(color, 12f))
        }
    }

    private fun star5(cx: Float, cy: Float, r: Float, inner: Float) = Path().apply {
        for (i in 0 until 10) {
            val a = -PI / 2 + i * PI / 5
            val rr = if (i % 2 == 0) r else r * inner
            val x = (cx + rr * cos(a)).toFloat(); val y = (cy + rr * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun bigGlyph(c: Canvas, s: String, color: Int, edge: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER; textSize = 240f }
        val fm = p.fontMetrics
        val y = 128f - (fm.ascent + fm.descent) / 2f
        p.style = Paint.Style.STROKE; p.strokeWidth = 22f; p.strokeJoin = Paint.Join.ROUND; p.color = edge
        c.drawText(s, 128f, y, p)
        p.style = Paint.Style.FILL; p.color = color
        c.drawText(s, 128f, y, p)
    }

    init {
        chat()
        video()
        fx()
    }

    // ------------------------------------------------------------ chat and notifications

    private fun chat() {
        var id = 370
        add(id++, "Chat", "Speech bubble blue", "speech bubble chat talk message blue", art = { c, _ -> bubble(c, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt()) })
        add(id++, "Chat", "Speech bubble yellow", "speech bubble chat talk message yellow", art = { c, _ -> bubble(c, 0xFFFFF176.toInt(), 0xFFFBC02D.toInt(), 0xFF8D6E00.toInt()) })
        add(id++, "Chat", "Speech bubble red", "speech bubble chat talk message red shout", art = { c, _ -> bubble(c, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt()) })
        add(id++, "Chat", "Typing dots", "typing dots three dots chat writing message waiting", frames = 3, fps = 4f, art = { c, f ->
            bubble(c, 0xFFECEFF1.toInt(), 0xFFB0BEC5.toInt(), 0xFF546E7A.toInt())
            for (i in 0 until 3) c.drawCircle(70f + i * 58f, 102f - (if (i == f) 16f else 0f), 15f, fillP().apply { color = if (i == f) 0xFF37474F.toInt() else 0xFF78909C.toInt() })
        })
        add(id++, "Chat", "Question bubble", "question mark bubble ask why what confused", art = { c, _ ->
            bubble(c, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt())
            fit(c, "?", 128f, 102f, 90f, WHITE, 130f)
        })
        add(id++, "Chat", "Exclamation bubble", "exclamation mark bubble alert shout important wow", art = { c, _ ->
            bubble(c, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt())
            fit(c, "!", 128f, 102f, 90f, WHITE, 130f)
        })
        add(id++, "Chat", "Conversation", "conversation bubbles chat talk dialogue discussion", art = { c, _ ->
            bubble(c, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 10f, 20f, 170f, 128f, true)
            bubble(c, WHITE, 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt(), 86f, 100f, 246f, 200f, false)
            for (i in 0 until 3) c.drawCircle(124f + i * 40f, 150f, 10f, fillP().apply { color = 0xFF78909C.toInt() })
        })
        add(id++, "Chat", "Notification bell", "notification bell ring alert alarm subscribe", live = 9, art = { c, _ ->
            val bell = Path().apply {
                moveTo(48f, 196f); cubicTo(70f, 172f, 66f, 122f, 76f, 96f); cubicTo(88f, 54f, 168f, 54f, 180f, 96f)
                cubicTo(190f, 122f, 186f, 172f, 208f, 196f); close()
            }
            gloss(c, bell, 0xFFFFE082.toInt(), 0xFFFF8F00.toInt(), 0xFF8D5A00.toInt(), 7f)
            c.drawCircle(128f, 50f, 12f, fillP().apply { color = 0xFFFFB300.toInt() })
            c.drawCircle(128f, 214f, 20f, fillP().apply { color = 0xFFFFB300.toInt() })
            badge(c, 196f, 70f, 34f, "1")
        })
        add(id++, "Chat", "Ringing phone", "phone ringing call incoming smartphone mobile", live = 5, frames = 2, fps = 4f, art = { c, f ->
            gloss(c, roundRect(80f, 22f, 176f, 234f, 24f), 0xFF546E7A.toInt(), 0xFF263238.toInt(), 0xFF000000.toInt(), 6f)
            c.drawRoundRect(RectF(90f, 48f, 166f, 196f), 8f, 8f, fillP().apply { color = 0xFF4DD0E1.toInt() })
            c.drawCircle(128f, 216f, 7f, fillP().apply { color = 0xFF90A4AE.toInt() })
            if (f == 1) for (side in listOf(-1f, 1f)) for (k in 0 until 2) {
                val x = 128f + side * (84f + k * 22f)
                c.drawArc(RectF(x - 12f, 96f, x + 12f, 160f), if (side < 0) 120f else -60f, 120f, false, lineP(0xFF78909C.toInt(), 8f))
            }
        })
        add(id++, "Chat", "Incoming message", "incoming message email mail inbox new letter", frames = 2, fps = 2.5f, art = { c, f ->
            envelope(c)
            badge(c, 214f, 62f, if (f == 0) 32f else 38f, "1")
        })
        add(id++, "Chat", "Message sent", "message sent send plane delivered paper airplane", art = { c, _ ->
            gloss(c, planePath(), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt(), 7f)
            c.drawLine(240f, 22f, 128f, 158f, lineP(0xFF0B3D7A.toInt(), 6f))
            c.drawCircle(196f, 196f, 40f, fillP().apply { color = 0xFF00C853.toInt() })
            c.drawCircle(196f, 196f, 40f, lineP(WHITE, 6f))
            c.drawPath(Path().apply { moveTo(176f, 196f); lineTo(192f, 212f); lineTo(218f, 180f) }, lineP(WHITE, 9f))
        })
        add(id++, "Chat", "Message received", "message received inbox download arrive mail", frames = 2, fps = 2f, art = { c, f ->
            envelope(c)
            val y = if (f == 0) 0f else 10f
            c.drawLine(128f, 12f + y, 128f, 62f + y, lineP(0xFF00C853.toInt(), 18f))
            c.drawPath(Path().apply { moveTo(98f, 44f + y); lineTo(128f, 80f + y); lineTo(158f, 44f + y); close() }, fillP().apply { color = 0xFF00C853.toInt() })
        })
        add(id++, "Chat", "Email alert", "email notification mail alert inbox new message at", live = 4, art = { c, _ ->
            envelope(c)
            c.drawCircle(214f, 62f, 26f, fillP().apply { color = 0xFFE53935.toInt() })
            c.drawCircle(214f, 62f, 26f, lineP(WHITE, 6f))
        })
        add(id++, "Chat", "Phone call", "telephone call phone handset ring green answer", live = 5, art = { c, _ ->
            c.drawCircle(128f, 128f, 112f, fillP().apply { color = 0xFF00C853.toInt() })
            c.drawCircle(128f, 128f, 112f, lineP(0xFF005A2B.toInt(), 8f))
            c.drawArc(RectF(64f, 74f, 188f, 198f), 110f, 100f, false, lineP(WHITE, 34f))
            c.drawCircle(76f, 156f, 24f, fillP().apply { color = WHITE })
            c.drawCircle(150f, 82f, 24f, fillP().apply { color = WHITE })
        })
        add(id++, "Chat", "Loudspeaker", "loudspeaker horn speaker announcement sound public", frames = 3, fps = 3f, art = { c, f ->
            c.drawRoundRect(RectF(26f, 96f, 82f, 160f), 10f, 10f, fillP().apply { color = 0xFF455A64.toInt() })
            val cone = Path().apply { moveTo(82f, 96f); lineTo(160f, 48f); lineTo(160f, 208f); lineTo(82f, 160f); close() }
            gloss(c, cone, 0xFFCFD8DC.toInt(), 0xFF78909C.toInt(), 0xFF263238.toInt(), 7f)
            coneArcs(c, 160f, 128f, f + 1, 0xFF1565C0.toInt())
        })
        add(id++, "Chat", "Megaphone", "megaphone announcement shout loud speaker protest news call", live = 3, frames = 2, fps = 3f, art = { c, f ->
            val cone = Path().apply { moveTo(26f, 108f); lineTo(112f, 98f); lineTo(196f, 40f); lineTo(196f, 216f); lineTo(112f, 158f); lineTo(26f, 148f); close() }
            gloss(c, cone, 0xFFFF8A65.toInt(), 0xFFD84315.toInt(), 0xFF7F2A0A.toInt(), 7f)
            c.drawRoundRect(RectF(56f, 150f, 92f, 214f), 8f, 8f, fillP().apply { color = 0xFF5D4037.toInt() })
            for (k in 0 until f + 1) c.drawArc(RectF(172f + k * 22f, 60f, 236f + k * 22f, 196f), -50f, 100f, false, lineP(0xFFFFC107.toInt(), 11f))
        })
        add(id++, "Chat", "Announcement banner", "announcement banner notice news important update", art = { c, _ ->
            gloss(c, roundRect(8f, 76f, 248f, 180f, 18f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), WHITE, 7f)
            fit(c, "ANNOUNCEMENT", 128f, 128f, 210f, WHITE, 50f)
        })
        add(id++, "Chat", "Chat alert", "chat notification message bubble badge unread", art = { c, _ ->
            bubble(c, WHITE, 0xFFCFD8DC.toInt(), 0xFF546E7A.toInt(), 16f, 36f, 220f, 180f)
            for (i in 0 until 3) c.drawLine(52f, 78f + i * 28f, 184f - (if (i == 2) 50f else 0f), 78f + i * 28f, lineP(0xFF90A4AE.toInt(), 10f))
            badge(c, 208f, 54f, 36f, "1")
        })
        add(id++, "Chat", "Subscribe button", "subscribe button youtube channel click follow red", frames = 3, fps = 1f, art = { c, f ->
            if (f < 2) {
                gloss(c, roundRect(10f, 82f, 246f, 174f, 20f), if (f == 0) 0xFFFF5252.toInt() else 0xFFE53935.toInt(), if (f == 0) 0xFFD50000.toInt() else 0xFFB71C1C.toInt(), WHITE, 6f)
                fit(c, "SUBSCRIBE", 128f, 128f, 200f, WHITE, 50f)
            } else {
                gloss(c, roundRect(10f, 82f, 246f, 174f, 20f), 0xFFCFD8DC.toInt(), 0xFF90A4AE.toInt(), 0xFF546E7A.toInt(), 6f)
                fit(c, "SUBSCRIBED", 128f, 128f, 200f, INK, 48f)
            }
        })
        add(id++, "Chat", "Like badge", "like notification heart love react red", frames = 2, fps = 2.5f, art = { c, f ->
            val k = if (f == 0) 1f else 1.12f
            gloss(c, roundRect(28f, 76f, 228f, 180f, 52f), 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), WHITE, 6f)
            gloss(c, heartPath(88f, 130f, 0.3f * k), WHITE, 0xFFFFCDD2.toInt(), 0xFF7F0000.toInt(), 3f)
            fit(c, "1", 168f, 128f, 50f, WHITE, 80f)
        })
        add(id++, "Chat", "Follow button", "follow button new friend add plus social", frames = 2, fps = 1f, art = { c, f ->
            if (f == 0) {
                gloss(c, roundRect(14f, 82f, 242f, 174f, 46f), 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), WHITE, 6f)
                fit(c, "+ FOLLOW", 128f, 128f, 190f, WHITE, 50f)
            } else {
                gloss(c, roundRect(14f, 82f, 242f, 174f, 46f), WHITE, 0xFFECEFF1.toInt(), 0xFF1565C0.toInt(), 6f)
                fit(c, "FOLLOWING", 128f, 128f, 190f, 0xFF1565C0.toInt(), 46f)
            }
        })
        add(id++, "Chat", "Share icon", "share send social network link spread", live = 4, art = { c, _ ->
            val p = lineP(0xFF37474F.toInt(), 12f)
            c.drawLine(70f, 128f, 186f, 62f, p); c.drawLine(70f, 128f, 186f, 194f, p)
            for ((x, y, col) in listOf(Triple(64f, 128f, 0xFF64B5F6.toInt()), Triple(192f, 58f, 0xFF66BB6A.toInt()), Triple(192f, 198f, 0xFFFFA726.toInt()))) {
                c.drawCircle(x, y, 38f, fillP().apply { color = col })
                c.drawCircle(x, y, 38f, lineP(0xFF37474F.toInt(), 8f))
            }
        })
        add(id++, "Chat", "Comment bubble", "comment bubble reply text lines write say", art = { c, _ ->
            bubble(c, WHITE, 0xFFECEFF1.toInt(), 0xFF546E7A.toInt(), 16f, 36f, 240f, 176f)
            for (i in 0 until 3) c.drawLine(52f, 76f + i * 28f, 204f - (if (i == 2) 70f else 0f), 76f + i * 28f, lineP(0xFF90A4AE.toInt(), 10f))
        })
        add(id++, "Chat", "New message alert", "new message alert unread notification envelope", frames = 2, fps = 3f, art = { c, f ->
            envelope(c)
            c.drawRoundRect(RectF(120f, 14f, 244f, 70f), 22f, 22f, fillP().apply { color = if (f == 0) 0xFFFF5252.toInt() else 0xFFC62828.toInt() })
            c.drawRoundRect(RectF(120f, 14f, 244f, 70f), 22f, 22f, lineP(WHITE, 5f))
            fit(c, "NEW", 182f, 42f, 90f, WHITE, 38f)
        })
    }

    // ------------------------------------------------------------ video and audio

    private fun clapperTop(c: Canvas) {
        c.save()
        c.clipRect(20f, 56f, 236f, 92f)
        c.drawRect(20f, 56f, 236f, 92f, fillP().apply { color = INK })
        var x = 8f
        while (x < 250f) {
            c.drawPath(Path().apply { moveTo(x, 92f); lineTo(x + 22f, 56f); lineTo(x + 44f, 56f); lineTo(x + 22f, 92f); close() }, fillP().apply { color = WHITE })
            x += 54f
        }
        c.restore()
    }

    private fun blade(c: Canvas, angle: Float) {
        c.save()
        c.rotate(angle, 128f, 128f)
        val b = Path().apply { moveTo(128f, 116f); lineTo(244f, 126f); lineTo(128f, 140f); close() }
        gloss(c, b, 0xFFECEFF1.toInt(), 0xFF90A4AE.toInt(), 0xFF37474F.toInt(), 5f)
        c.drawLine(128f, 128f, 64f, 128f, lineP(0xFF37474F.toInt(), 9f))
        c.drawCircle(46f, 128f, 24f, lineP(0xFFE53935.toInt(), 13f))
        c.restore()
    }

    private fun roundBtn(c: Canvas, top: Int, bot: Int, edge: Int) {
        gloss(c, Path().apply { addCircle(128f, 128f, 112f, Path.Direction.CW) }, top, bot, edge, 8f)
    }

    private fun tri(c: Canvas, x: Float, y: Float, s: Float, color: Int = WHITE) {
        c.drawPath(Path().apply { moveTo(x - s * 0.6f, y - s); lineTo(x - s * 0.6f, y + s); lineTo(x + s, y); close() }, fillP().apply { this.color = color })
    }

    private fun video() {
        var id = 400
        add(id++, "Video", "Camera shutter", "camera photo shutter flash picture snap capture", frames = 2, fps = 2f, art = { c, f ->
            gloss(c, roundRect(88f, 50f, 170f, 86f, 10f), 0xFF607D8B.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 5f)
            gloss(c, roundRect(16f, 74f, 240f, 214f, 26f), 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 7f)
            c.drawCircle(128f, 146f, 56f, fillP().apply { color = 0xFFCFD8DC.toInt() })
            c.drawCircle(128f, 146f, 42f, fillP().apply { color = 0xFF1A237E.toInt() })
            c.drawCircle(128f, 146f, 20f, fillP().apply { color = 0xFF3949AB.toInt() })
            shine(c, 112f, 130f, 12f, 7f)
            c.drawRoundRect(RectF(188f, 90f, 222f, 106f), 4f, 4f, fillP().apply { color = 0xFFFFEB3B.toInt() })
            if (f == 1) {
                glow(c, 205f, 98f, 70f, 0xFFFFF59D.toInt())
                c.drawPath(star4(205f, 98f, 44f, 0.3f), fillP().apply { color = WHITE })
            }
        })
        add(id++, "Video", "Film reel", "film reel movie cinema video spin roll", live = 6, art = { c, _ ->
            gloss(c, Path().apply { addCircle(128f, 128f, 112f, Path.Direction.CW) }, 0xFF78909C.toInt(), 0xFF37474F.toInt(), 0xFF1C262B.toInt(), 8f)
            for (i in 0 until 5) {
                val a = rad(i * 72f - 90f)
                c.drawCircle((128 + 62 * cos(a)).toFloat(), (128 + 62 * sin(a)).toFloat(), 22f, fillP().apply { color = 0xFF1C262B.toInt() })
            }
            c.drawCircle(128f, 128f, 18f, fillP().apply { color = 0xFF1C262B.toInt() })
        })
        add(id++, "Video", "Clapperboard", "clapperboard clapper movie film action take cinema slate", frames = 2, fps = 2f, art = { c, f ->
            c.drawRoundRect(RectF(20f, 96f, 236f, 226f), 10f, 10f, fillP().apply { color = INK })
            for (i in 0 until 3) c.drawLine(40f, 130f + i * 30f, 216f - (if (i == 2) 70f else 0f), 130f + i * 30f, lineP(WHITE, 7f))
            c.save()
            if (f == 0) c.rotate(-20f, 20f, 92f)
            c.translate(0f, if (f == 0) 0f else 4f)
            clapperTop(c)
            c.restore()
        })
        add(id++, "Video", "Music notes", "music notes song melody audio double note beat", live = 2, art = { c, _ ->
            val col = 0xFF7E57C2.toInt(); val dk = 0xFF4527A0.toInt()
            for (nx in listOf(76f, 176f)) {
                c.save(); c.rotate(-20f, nx, 188f)
                c.drawOval(RectF(nx - 34f, 170f, nx + 12f, 206f), fillP().apply { color = col })
                c.restore()
                c.drawLine(nx + 8f, 190f, nx + 8f, 64f, lineP(dk, 11f))
            }
            gloss(c, Path().apply { moveTo(84f, 60f); lineTo(184f, 40f); lineTo(184f, 80f); lineTo(84f, 100f); close() }, 0xFF9575CD.toInt(), 0xFF5E35B1.toInt(), dk, 5f)
        })
        add(id++, "Video", "Video timeline", "video timeline editing tracks clips playhead cut edit", frames = 4, fps = 3f, art = { c, f ->
            c.drawRoundRect(RectF(10f, 36f, 246f, 220f), 16f, 16f, fillP().apply { color = INK })
            val cols = intArrayOf(0xFF42A5F5.toInt(), 0xFF66BB6A.toInt(), 0xFFFFA726.toInt())
            val xs = arrayOf(floatArrayOf(22f, 120f, 128f, 230f), floatArrayOf(22f, 80f, 90f, 200f), floatArrayOf(60f, 170f, 180f, 230f))
            for (r in 0 until 3) {
                val y = 56f + r * 52f
                c.drawRoundRect(RectF(xs[r][0], y, xs[r][1], y + 38f), 8f, 8f, fillP().apply { color = cols[r] })
                c.drawRoundRect(RectF(xs[r][2], y, xs[r][3], y + 38f), 8f, 8f, fillP().apply { color = cols[(r + 1) % 3] })
            }
            val px = 50f + f * 52f
            c.drawLine(px, 44f, px, 212f, lineP(WHITE, 6f))
            c.drawPath(Path().apply { moveTo(px - 12f, 36f); lineTo(px + 12f, 36f); lineTo(px, 56f); close() }, fillP().apply { color = WHITE })
        })
        add(id++, "Video", "Scissors", "scissors cut edit trim split clip", frames = 2, fps = 2f, art = { c, f ->
            val a = if (f == 0) 22f else 4f
            blade(c, -a); blade(c, a)
            c.drawCircle(128f, 128f, 10f, fillP().apply { color = 0xFF37474F.toInt() })
        })
        add(id++, "Video", "Transition flash", "transition flash burst white cut flare bright", frames = 3, fps = 6f, art = { c, f ->
            val r = floatArrayOf(50f, 92f, 122f)[f]
            glow(c, 128f, 128f, 124f, 0xFFFFF59D.toInt())
            c.drawPath(burst(128f, 128f, r, r * 0.42f, 12, f * 0.1f), fillP().apply { color = WHITE })
        })
        add(id++, "Video", "Subtitles", "subtitles captions text words appearing lines cc", frames = 3, fps = 1.5f, art = { c, f ->
            c.drawRoundRect(RectF(10f, 84f, 246f, 190f), 18f, 18f, fillP().apply { color = 0xE6263238.toInt() })
            val w = floatArrayOf(190f, 150f, 110f)
            for (i in 0..f) {
                val y = 112f + i * 28f
                c.drawRoundRect(RectF(128f - w[i] / 2f, y - 8f, 128f + w[i] / 2f, y + 8f), 8f, 8f, fillP().apply { color = WHITE })
            }
        })
        add(id++, "Video", "Video export", "video export upload share render save out", frames = 2, fps = 2f, art = { c, f ->
            gloss(c, roundRect(26f, 60f, 230f, 214f, 20f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 6f)
            tri(c, 124f, 150f, 30f, 0xFF90A4AE.toInt())
            c.save(); c.translate(0f, if (f == 0) 0f else -12f)
            c.drawLine(128f, 108f, 128f, 18f, lineP(0xFF00C853.toInt(), 22f))
            c.drawPath(Path().apply { moveTo(86f, 40f); lineTo(128f, 0f); lineTo(170f, 40f); close() }, fillP().apply { color = 0xFF00C853.toInt() })
            c.restore()
        })
        add(id++, "Video", "Rendering progress", "rendering progress loading bar percent export wait processing", frames = 4, fps = 1.5f, art = { c, f ->
            val pct = (f + 1) * 25
            fit(c, "$pct%", 128f, 66f, 130f, INK, 70f)
            c.drawRoundRect(RectF(20f, 110f, 236f, 166f), 28f, 28f, fillP().apply { color = 0xFFCFD8DC.toInt() })
            val w = 216f * pct / 100f
            val bar = fillP().apply { shader = LinearGradient(20f, 0f, 236f, 0f, 0xFF00E676.toInt(), 0xFF2979FF.toInt(), Shader.TileMode.CLAMP) }
            c.drawRoundRect(RectF(20f, 110f, 20f + w, 166f), 28f, 28f, bar)
            c.drawRoundRect(RectF(20f, 110f, 236f, 166f), 28f, 28f, lineP(0xFF546E7A.toInt(), 6f))
        })
        add(id++, "Video", "Green screen", "green screen chroma key background studio person", art = { c, _ ->
            gloss(c, roundRect(16f, 30f, 240f, 226f, 16f), 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt(), 7f)
            c.save(); c.clipRect(16f, 30f, 240f, 226f)
            c.drawCircle(128f, 108f, 34f, fillP().apply { color = 0xFF005A2B.toInt() })
            c.drawOval(RectF(60f, 150f, 196f, 270f), fillP().apply { color = 0xFF005A2B.toInt() })
            c.restore()
        })
        add(id++, "Video", "Video frame", "video frame screen play movie viewfinder player", art = { c, _ ->
            gloss(c, roundRect(14f, 40f, 242f, 216f, 20f), 0xFF455A64.toInt(), 0xFF1C262B.toInt(), 0xFF000000.toInt(), 7f)
            tri(c, 122f, 128f, 40f)
        })
        add(id++, "Video", "Play button", "play button start video go triangle", art = { c, _ ->
            roundBtn(c, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt()); tri(c, 124f, 128f, 56f)
        })
        add(id++, "Video", "Pause button", "pause button stop wait hold", art = { c, _ ->
            roundBtn(c, 0xFF64B5F6.toInt(), 0xFF1565C0.toInt(), 0xFF0B3D7A.toInt())
            c.drawRoundRect(RectF(80f, 76f, 114f, 180f), 8f, 8f, fillP().apply { color = WHITE })
            c.drawRoundRect(RectF(142f, 76f, 176f, 180f), 8f, 8f, fillP().apply { color = WHITE })
        })
        add(id++, "Video", "Fast forward", "fast forward skip speed next double arrow", art = { c, _ ->
            roundBtn(c, 0xFFFFB74D.toInt(), 0xFFEF6C00.toInt(), 0xFF8A3B00.toInt()); tri(c, 100f, 128f, 40f); tri(c, 160f, 128f, 40f)
        })
        add(id++, "Video", "Play and pause", "play pause toggle button player", frames = 2, fps = 1f, art = { c, f ->
            if (f == 0) { roundBtn(c, 0xFFFF6B6B.toInt(), 0xFFC62828.toInt(), 0xFF7F0000.toInt()); tri(c, 124f, 128f, 56f) }
            else {
                roundBtn(c, 0xFF69F0AE.toInt(), 0xFF00A152.toInt(), 0xFF005A2B.toInt())
                c.drawRoundRect(RectF(80f, 76f, 114f, 180f), 8f, 8f, fillP().apply { color = WHITE })
                c.drawRoundRect(RectF(142f, 76f, 176f, 180f), 8f, 8f, fillP().apply { color = WHITE })
            }
        })
        add(id++, "Video", "Live streaming", "live streaming broadcast signal wifi antenna waves", frames = 3, fps = 2.5f, art = { c, f ->
            c.drawCircle(128f, 128f, 24f, fillP().apply { color = 0xFFFF1744.toInt() })
            for (k in 0..f) {
                val r = 52f + k * 28f
                c.drawArc(RectF(128f - r, 128f - r, 128f + r, 128f + r), 140f, 80f, false, lineP(0xFFFF1744.toInt(), 12f))
                c.drawArc(RectF(128f - r, 128f - r, 128f + r, 128f + r), -40f, 80f, false, lineP(0xFFFF1744.toInt(), 12f))
            }
        })
    }

    // ------------------------------------------------------------ visual effects

    private fun fx() {
        var id = 430
        add(id++, "Fx", "Rotating star", "star spin rotate gold shine award rating", live = 6, art = { c, _ ->
            gloss(c, star5(128f, 132f, 116f, 0.46f), 0xFFFFF176.toInt(), 0xFFFFA000.toInt(), 0xFF8D5A00.toInt(), 7f)
            shine(c, 100f, 90f, 18f, 8f)
        })
        add(id++, "Fx", "Glowing circle", "glow circle light orb shine cyan energy", frames = 2, fps = 2f, art = { c, f ->
            glow(c, 128f, 128f, if (f == 0) 124f else 104f, 0xFF00E5FF.toInt())
            c.drawCircle(128f, 128f, 54f, fillP().apply { shader = RadialGradient(128f, 128f, 54f, WHITE, 0xFF00E5FF.toInt(), Shader.TileMode.CLAMP) })
        })
        add(id++, "Fx", "Spinning square", "square spin rotate shape purple box", live = 6, art = { c, _ ->
            gloss(c, roundRect(48f, 48f, 208f, 208f, 28f), 0xFFBA68C8.toInt(), 0xFF6A1B9A.toInt(), 0xFF38006B.toInt(), 8f)
            shine(c, 90f, 82f, 24f, 10f)
        })
        add(id++, "Fx", "Neon triangle", "triangle neon glow pink outline shape", live = 7, art = { c, _ ->
            val t = Path().apply { moveTo(128f, 36f); lineTo(224f, 206f); lineTo(32f, 206f); close() }
            val w = floatArrayOf(38f, 26f, 16f, 7f)
            val al = intArrayOf(40, 70, 130, 255)
            for (i in 0 until 4) c.drawPath(t, lineP((0xFF4081.toInt() and 0x00FFFFFF) or (al[i] shl 24), w[i]))
            c.drawPath(t, lineP(WHITE, 3f))
        })
        add(id++, "Fx", "Spiral", "spiral swirl hypnosis hypnotic spin twist", live = 6, art = { c, _ ->
            val p = Path()
            var t = 0
            while (t <= 900) {
                val r = 6f + t / 900f * 112f
                val a = rad(t.toFloat())
                val x = (128 + r * cos(a)).toFloat(); val y = (128 + r * sin(a)).toFloat()
                if (t == 0) p.moveTo(x, y) else p.lineTo(x, y)
                t += 8
            }
            val paint = lineP(0xFF7C4DFF.toInt(), 13f).apply { shader = LinearGradient(0f, 0f, 256f, 256f, 0xFFFF4081.toInt(), 0xFF00E5FF.toInt(), Shader.TileMode.CLAMP) }
            c.drawPath(p, paint)
        })
        add(id++, "Fx", "Sparkles", "sparkles stars twinkle shine glitter magic", frames = 3, fps = 4f, art = { c, f ->
            val big = floatArrayOf(86f, 70f, 98f)[f]
            val mid = floatArrayOf(46f, 58f, 40f)[f]
            val small = floatArrayOf(30f, 22f, 36f)[f]
            gloss(c, star4(112f, 132f, big, 0.28f), 0xFFFFFDE7.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 4f)
            gloss(c, star4(200f, 60f, mid, 0.28f), 0xFFFFFDE7.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 3f)
            gloss(c, star4(196f, 202f, small, 0.28f), 0xFFFFFDE7.toInt(), 0xFFFFC107.toInt(), 0xFFB38600.toInt(), 3f)
        })
        add(id++, "Fx", "Shining diamond", "diamond gem jewel shine luxury crystal rich", frames = 2, fps = 2f, art = { c, f ->
            val g = Path().apply { moveTo(72f, 58f); lineTo(184f, 58f); lineTo(238f, 112f); lineTo(128f, 238f); lineTo(18f, 112f); close() }
            gloss(c, g, 0xFFB2EBF2.toInt(), 0xFF00ACC1.toInt(), 0xFF006064.toInt(), 7f)
            val l = lineP(0x99FFFFFF.toInt(), 5f)
            c.drawLine(18f, 112f, 238f, 112f, l); c.drawLine(72f, 58f, 100f, 112f, l); c.drawLine(184f, 58f, 156f, 112f, l)
            c.drawLine(100f, 112f, 128f, 238f, l); c.drawLine(156f, 112f, 128f, 238f, l)
            if (f == 1) c.drawPath(star4(176f, 78f, 38f, 0.28f), fillP().apply { color = WHITE })
        })
        add(id++, "Fx", "Floating bubbles", "bubbles floating rise water soap air bubble", frames = 4, fps = 3f, art = { c, f ->
            val bx = floatArrayOf(60f, 118f, 176f, 210f, 90f)
            val br = floatArrayOf(28f, 22f, 32f, 20f, 18f)
            for (i in 0 until 5) {
                val t = ((f / 4f) + i * 0.2f) % 1f
                val y = 232f - t * 208f
                val x = bx[i] + (sin(t * 6.28f + i) * 8f).toFloat()
                c.drawCircle(x, y, br[i], fillP().apply { color = 0x33B3E5FC })
                c.drawCircle(x, y, br[i], lineP(0xFF81D4FA.toInt(), 5f))
                c.drawCircle(x - br[i] * 0.35f, y - br[i] * 0.35f, br[i] * 0.2f, fillP().apply { color = WHITE })
            }
        })
        add(id++, "Fx", "Dust cloud", "dust cloud puff smoke poof cartoon landing run", frames = 2, fps = 4f, art = { c, f ->
            val sp = 46f + f * 14f
            val r = 34f + f * 8f
            for (i in 0 until 6) {
                val a = rad(i * 60f + 20f)
                val x = (128 + sp * cos(a)).toFloat(); val y = (140 + sp * 0.7f * sin(a)).toFloat()
                c.drawCircle(x, y, r, fillP().apply { color = 0xFFF5F5F5.toInt() })
                c.drawCircle(x, y, r, lineP(0xFFB0BEC5.toInt(), 5f))
            }
            c.drawCircle(128f, 140f, r + 6f, fillP().apply { color = WHITE })
        })
        add(id++, "Fx", "Flash burst", "flash burst explosion pop impact comic boom star bang", frames = 2, fps = 5f, art = { c, f ->
            gloss(c, burst(128f, 128f, 120f, 56f, 10, f * 0.16f), 0xFFFFF176.toInt(), 0xFFFF9800.toInt(), 0xFFB71C1C.toInt(), 6f)
            c.drawPath(burst(128f, 128f, 70f, 34f, 10, f * 0.16f), fillP().apply { color = WHITE })
        })
        for ((n, col) in listOf("Dark" to 0xFF263238, "White" to 0xFFFFFFFF)) {
            val cc = col.toInt()
            add(id++, "Fx", "Speed lines $n", "speed lines anime fast action focus zoom rush ${n.lowercase()}", frames = 3, fps = 8f, art = { c, f ->
                for (i in 0 until 30) {
                    val a = rad(i * 12f + hz(f, i) * 8f)
                    val r0 = 64f + hz(f * 3 + 1, i) * 36f
                    val r1 = 112f + hz(f * 5 + 2, i) * 18f
                    c.drawLine((128 + r0 * cos(a)).toFloat(), (128 + r0 * sin(a)).toFloat(), (128 + r1 * cos(a)).toFloat(), (128 + r1 * sin(a)).toFloat(), lineP(cc, 6f))
                }
            })
        }
        add(id++, "Fx", "Motion trails", "motion trails speed streaks fast move wind lines", frames = 3, fps = 6f, art = { c, f ->
            for (i in 0 until 7) {
                val y = 50f + i * 26f
                val x0 = 20f + hz(f * 7 + 1, i) * 70f
                val x1 = x0 + 90f + hz(f * 3 + 2, i) * 100f
                c.drawLine(x0, y + 5f, x1, y + 5f, lineP(0x55000000, 10f))
                c.drawLine(x0, y, x1, y, lineP(WHITE, 10f))
            }
        })
        add(id++, "Fx", "Floating hearts", "hearts floating love rise romance like", frames = 4, fps = 3f, art = { c, f ->
            val hx = floatArrayOf(70f, 130f, 186f, 100f, 168f)
            val hk = floatArrayOf(0.28f, 0.36f, 0.24f, 0.2f, 0.3f)
            for (i in 0 until 5) {
                val t = ((f / 4f) + i * 0.2f) % 1f
                val y = 232f - t * 200f
                val x = hx[i] + (sin(t * 6.28f + i) * 9f).toFloat()
                gloss(c, heartPath(x, y, hk[i]), 0xFFFF8A9B.toInt(), 0xFFE0264A.toInt(), 0xFF8B0F25.toInt(), 3f)
            }
        })
        add(id++, "Fx", "Big question mark", "question mark why ask confused doubt what", live = 7, art = { c, _ -> bigGlyph(c, "?", 0xFFFFC107.toInt(), 0xFF3E2723.toInt()) })
        add(id++, "Fx", "Big exclamation mark", "exclamation mark wow alert important attention", live = 4, art = { c, _ -> bigGlyph(c, "!", 0xFFFF5252.toInt(), 0xFF3E2723.toInt()) })
        add(id++, "Fx", "Loading dots", "dots three dots loading wait typing thinking", frames = 3, fps = 3f, art = { c, f ->
            for (i in 0 until 3) {
                val on = i == f
                c.drawCircle(52f + i * 76f, 128f - (if (on) 12f else 0f), if (on) 32f else 26f, fillP().apply { color = if (on) 0xFF2979FF.toInt() else 0xFF90A4AE.toInt() })
            }
        })
        add(id++, "Fx", "Infinity", "infinity loop forever endless eight symbol", live = 4, art = { c, _ ->
            val p = Path()
            var k = 0
            while (k <= 360) {
                val t = rad(k.toFloat())
                val d = 1.0 + sin(t) * sin(t)
                val x = (128 + 108 * cos(t) / d).toFloat(); val y = (128 + 108 * sin(t) * cos(t) / d).toFloat()
                if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
                k += 5
            }
            p.close()
            val paint = lineP(0xFF00E5FF.toInt(), 24f).apply { shader = LinearGradient(10f, 0f, 246f, 0f, intArrayOf(0xFFFF4081.toInt(), 0xFFFFC107.toInt(), 0xFF00E676.toInt(), 0xFF00E5FF.toInt(), 0xFF7C4DFF.toInt()), null, Shader.TileMode.CLAMP) }
            c.drawPath(p, paint)
        })
        add(id++, "Fx", "Floating particles", "particles dust floating glitter magic dots rise lights", frames = 4, fps = 3f, art = { c, f ->
            val cols = intArrayOf(WHITE, 0xFFFFF59D.toInt(), 0xFF80DEEA.toInt())
            for (i in 0 until 12) {
                val t = ((f / 4f) + hz(i, 4)) % 1f
                val x = 20f + hz(i, 1) * 216f + (sin(t * 6.28f + i) * 6f).toFloat()
                val y = 240f - t * 224f
                val r = 5f + hz(i, 2) * 8f
                c.drawCircle(x, y, r * 2.2f, fillP().apply { color = 0x22FFFFFF })
                c.drawCircle(x, y, r, fillP().apply { color = cols[i % 3] })
            }
        })
        for ((n, col) in listOf("cyan" to 0xFF00E5FF, "gold" to 0xFFFFC400)) {
            val cc = col.toInt()
            add(id++, "Fx", "Glowing ring $n", "ring glow circle halo portal energy $n", live = 4, art = { c, _ ->
                val w = floatArrayOf(40f, 26f, 15f, 6f)
                val al = intArrayOf(40, 80, 140, 255)
                for (i in 0 until 4) c.drawCircle(128f, 128f, 82f, lineP((cc and 0x00FFFFFF) or (al[i] shl 24), w[i]))
            })
        }
        add(id++, "Fx", "Confetti", "confetti party celebration colourful pieces win", frames = 3, fps = 5f, art = { c, f ->
            val cols = intArrayOf(0xFFFF4081.toInt(), 0xFFFFC107.toInt(), 0xFF00E5FF.toInt(), 0xFF69F0AE.toInt(), 0xFF7C4DFF.toInt(), 0xFFFF7043.toInt())
            for (i in 0 until 22) {
                val x = 14f + hz(f, i) * 228f
                val y = 14f + hz(f + 5, i * 3) * 228f
                c.save(); c.rotate(hz(f + 9, i) * 360f, x, y)
                c.drawRect(x - 10f, y - 5f, x + 10f, y + 5f, fillP().apply { color = cols[i % 6] })
                c.restore()
            }
        })
        add(id++, "Fx", "Loading circle", "loading circle spinner wait progress buffering", frames = 8, fps = 10f, art = { c, f ->
            for (i in 0 until 8) {
                val a = rad(i * 45f - 90f)
                val age = (i - f + 8) % 8
                val al = (255 - age * 28).coerceIn(30, 255)
                c.drawCircle((128 + 80 * cos(a)).toFloat(), (128 + 80 * sin(a)).toFloat(), 16f, fillP().apply { color = (0xFF2979FF.toInt() and 0x00FFFFFF) or (al shl 24) })
            }
        })
    }
}
