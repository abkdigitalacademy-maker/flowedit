package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlin.math.ceil

enum class PopKind { TEXT, PICTURE, ARROW }

enum class PopAnim(val label: String) { POP("Pop"), FADE("Fade"), SLIDE("Slide up"), NONE("None") }

/**
 * Something that pops onto a scene. [x], [y] is its centre as a share of the frame.
 * For text [size] is the letter size (1 = big), for pictures and arrows it is the width as a share of the frame.
 * If [toX]/[toY] are set the pop glides there while it is on screen.
 */
/** Text looks for pop text. */
enum class PopFont(val label: String, val family: String, val bold: Boolean, val italic: Boolean) {
    BOLD("Bold", "sans-serif", true, false),
    HEAVY("Heavy", "sans-serif-black", false, false),
    COMIC("Comic", "casual", true, false),
    HAND("Handwritten", "cursive", true, false),
    TYPEWRITER("Typewriter", "monospace", true, false),
    SERIF("Serif", "serif", true, false),
    NEWS("Headline", "sans-serif-condensed", true, false),
    SLANT("Slanted", "sans-serif", true, true)
}

data class Pop(
    val id: Long,
    val kind: PopKind,
    val text: String = "Your text",
    val imageUri: String? = null,
    val imageName: String? = null,
    val colour: Int = 0xFFFFFFFF.toInt(),
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val size: Float = 0.4f,
    val angle: Float = 0f,
    val startSec: Float = 0.5f,
    val durSec: Float = 2.5f,
    val anim: PopAnim = PopAnim.POP,
    val toX: Float? = null,
    val toY: Float? = null,
    /** How see-through it is (1 = solid). */
    val opacity: Float = 1f,
    /** 0..3 sticks it to a corner (top left, top right, bottom left, bottom right); -1 = free. */
    val anchor: Int = -1,
    /** A shape that hides the rest of a picture pop. */
    val mask: MaskSpec? = null,
    /** Pop text only: the look of the letters, a dark box behind them, and the black outline. */
    val font: PopFont = PopFont.BOLD,
    val box: Boolean = false,
    val edge: Boolean = true,
    /** The sound this pop plays when it appears. Null = the project's own pop sound. [mute] = no sound at all. */
    val sound: SoundRef? = null,
    val mute: Boolean = false
)

class PopLook(val scale: Float, val alpha: Float, val x: Float, val y: Float)

object PopMotion {
    private fun easeOutBack(v: Float): Float {
        val x = v.coerceIn(0f, 1f) - 1f
        val c1 = 1.70158f
        return 1f + (c1 + 1f) * x * x * x + c1 * x * x
    }

    private fun smooth(p: Float): Float {
        val x = p.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /** How the pop looks [tSec] seconds into the scene, or null if it is not on screen then. */
    fun at(p: Pop, tSec: Float): PopLook? {
        val local = tSec - p.startSec
        if (local < 0f || local > p.durSec) return null
        val fadeOut = ((p.durSec - local) / 0.2f).coerceIn(0f, 1f)
        val intro = (local / 0.3f).coerceIn(0f, 1f)
        var scale = 1f
        var alpha = 1f
        var dy = 0f
        when (p.anim) {
            PopAnim.POP -> { scale = easeOutBack(intro); alpha = fadeOut }
            PopAnim.FADE -> alpha = intro * fadeOut
            PopAnim.SLIDE -> { alpha = intro * fadeOut; dy = (1f - smooth(intro)) * 0.06f }
            PopAnim.NONE -> alpha = fadeOut
        }
        var x = p.x
        var y = p.y
        if (p.toX != null) {
            val k = smooth(local / p.durSec.coerceAtLeast(0.1f))
            x = p.x + (p.toX - p.x) * k
            y = p.y + ((p.toY ?: p.y) - p.y) * k
        }
        return PopLook(scale, alpha * p.opacity, x, y + dy)
    }
}

/** Draws pop text and arrows into pictures, once. Pictures are loaded elsewhere. */
object PopBitmap {
    fun text(p: Pop, frameWidthPx: Int): Bitmap {
        val fontPx = (p.size * frameWidthPx * 0.07f).coerceAtLeast(14f)
        val maxWidth = (frameWidthPx * 0.9f).toInt().coerceAtLeast(50)
        val fill = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.colour
            textSize = fontPx
            typeface = Typeface.create(Typeface.create(p.font.family, Typeface.NORMAL), if (p.font.bold && p.font.italic) Typeface.BOLD_ITALIC else if (p.font.bold) Typeface.BOLD else if (p.font.italic) Typeface.ITALIC else Typeface.NORMAL)
        }
        val edge = TextPaint(fill).apply {
            style = Paint.Style.STROKE
            strokeWidth = fontPx * 0.2f
            strokeJoin = Paint.Join.ROUND
            color = Color.BLACK
        }
        val text = p.text.ifEmpty { " " }
        val first = StaticLayout.Builder.obtain(text, 0, text.length, fill, maxWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        var widest = 1f
        for (i in 0 until first.lineCount) widest = maxOf(widest, first.getLineWidth(i))
        val width = ceil(widest).toInt() + 2
        val layoutFill = StaticLayout.Builder.obtain(text, 0, text.length, fill, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        val layoutEdge = StaticLayout.Builder.obtain(text, 0, text.length, edge, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        val pad = (fontPx * 0.15f).toInt() + 2
        val bmp = Bitmap.createBitmap(width + pad * 2, layoutFill.height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.translate(pad.toFloat(), pad.toFloat())
        if (p.box) {
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 0, 0, 0) }
            canvas.drawRoundRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), fontPx * 0.4f, fontPx * 0.4f, boxPaint)
        }
        if (p.edge) layoutEdge.draw(canvas)
        layoutFill.draw(canvas)
        return bmp
    }

    /** An arrow pointing to the right; the pop's angle turns it. */
    fun arrow(p: Pop): Bitmap {
        val bmp = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val path = Path().apply {
            moveTo(20f, 96f); lineTo(320f, 96f); lineTo(320f, 30f); lineTo(492f, 128f)
            lineTo(320f, 226f); lineTo(320f, 160f); lineTo(20f, 160f); close()
        }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 14f; strokeJoin = Paint.Join.ROUND; color = Color.BLACK
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = p.colour }
        canvas.drawPath(path, edge)
        canvas.drawPath(path, fill)
        return bmp
    }
}

/** Where the centre of a corner-stuck pop is, in pixels. [halfW], [halfH] is half its size. */
fun anchorCentre(anchor: Int, halfW: Float, halfH: Float, frameW: Float, frameH: Float): Pair<Float, Float> {
    val m = frameW * 0.03f
    val x = if (anchor == 0 || anchor == 2) m + halfW else frameW - m - halfW
    val y = if (anchor == 0 || anchor == 1) m + halfH else frameH - m - halfH
    return Pair(x, y)
}
