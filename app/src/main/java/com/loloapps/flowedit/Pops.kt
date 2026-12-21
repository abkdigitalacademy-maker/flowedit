package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.DashPathEffect
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
    /** Captions that follow each other: no fade at the end, so nothing blinks. */
    val hold: Boolean = false,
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
    val mute: Boolean = false,
    /** Stickers (kind ARROW): 0 arrow, 1 circle, 2 square, 3 star, 4 heart, 5 speech bubble, 6 cross, 7 tick, 8 ring. */
    val shape: Int = 0,
    /** Volume of this pop's sound (0..1). -1 = use the project's pop volume. */
    val soundVol: Float = -1f,
    /** Pop text only: colour of the outline, a soft shadow, the box behind, and a coloured word (captions). */
    val edgeColour: Int = 0xFF000000.toInt(),
    val shadow: Boolean = false,
    val shadowColour: Int = 0xFF000000.toInt(),
    val shadowBlur: Float = 0.5f,
    val boxColour: Int = 0xFF000000.toInt(),
    val boxAlpha: Float = 0.725f,
    val hiliteFrom: Int = -1,
    val hiliteTo: Int = -1,
    val hiliteColour: Int = 0xFFFFEB3B.toInt(),
    /** A drawing made with a finger: x,y pairs (0..1 of the frame), a pair of -1 ends one stroke. Empty = not a drawing. */
    val path: List<Float> = emptyList(),
    /** Width divided by height of the frame the drawing was made on, and the pen width as a share of that width. */
    val pathAspect: Float = 1.78f,
    val stroke: Float = 0.012f,
    /** Pen style of a drawing: 0 solid, 1 glow, 2 dotted. */
    val brush: Int = 0,
    /** Live motion of a sticker (see StickerArt.motions): 0 none, 1 beat, 2 bounce, 3 wobble, 4 pulse, 5 shake, 6 spin, 7 float, 8 blink, 9 swing. */
    val live: Int = 0
)

/** [rot] turns the pop (degrees), [sx] and [sy] stretch it, on top of [scale]. */
class PopLook(val scale: Float, val alpha: Float, val x: Float, val y: Float, val rot: Float = 0f, val sx: Float = 1f, val sy: Float = 1f)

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
        val fadeOut = if (p.hold) 1f else ((p.durSec - local) / 0.2f).coerceIn(0f, 1f)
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
        var rot = 0f
        var sx = 1f
        var sy = 1f
        var mx = 0f
        var my = 0f
        var am = 1f
        if (p.live != 0) {
            val t = local
            val twoPi = 6.2831855f
            when (p.live) {
                1 -> {
                    val ph = (t * 1.2f) % 1f
                    val pulse = if (ph < 0.15f) kotlin.math.sin(ph / 0.15f * 3.1416f) else if (ph in 0.25f..0.4f) 0.7f * kotlin.math.sin((ph - 0.25f) / 0.15f * 3.1416f) else 0f
                    scale *= 1f + 0.18f * pulse
                }
                2 -> {
                    val b = kotlin.math.abs(kotlin.math.sin(t * 3.1416f * 1.6f))
                    my = -0.05f * b
                    sx = 1f + 0.06f * (1f - b); sy = 1f - 0.06f * (1f - b)
                }
                3 -> rot = 12f * kotlin.math.sin(t * twoPi * 1.5f)
                4 -> scale *= 1f + 0.1f * kotlin.math.sin(t * twoPi * 1.2f)
                5 -> { mx = 0.006f * kotlin.math.sin(t * 60f); rot = 3f * kotlin.math.sin(t * 47f) }
                6 -> rot = (t * 180f) % 360f
                7 -> { my = 0.02f * kotlin.math.sin(t * twoPi * 0.6f); rot = 4f * kotlin.math.sin(t * twoPi * 0.4f) }
                8 -> am = 0.35f + 0.65f * (0.5f + 0.5f * kotlin.math.sin(t * twoPi * 1.6f))
                9 -> rot = 20f * kotlin.math.sin(t * twoPi * 2f)
            }
        }
        return PopLook(scale, alpha * p.opacity * am, x + mx, y + dy + my, rot, sx, sy)
    }
}

/** Draws pop text and arrows into pictures, once. Pictures are loaded elsewhere. */
object PopBitmap {
    fun text(p: Pop, frameWidthPx: Int): Bitmap {
        val fontPx = (p.size * frameWidthPx * 0.07f).coerceAtLeast(14f)
        val maxWidth = (frameWidthPx * 0.9f).toInt().coerceAtLeast(50)
        val face = Typeface.create(Typeface.create(p.font.family, Typeface.NORMAL), if (p.font.bold && p.font.italic) Typeface.BOLD_ITALIC else if (p.font.bold) Typeface.BOLD else if (p.font.italic) Typeface.ITALIC else Typeface.NORMAL)
        val fill = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.colour
            textSize = fontPx
            typeface = face
        }
        val edge = TextPaint(fill).apply {
            style = Paint.Style.STROKE
            strokeWidth = fontPx * 0.2f
            strokeJoin = Paint.Join.ROUND
            color = p.edgeColour
        }
        val text = p.text.ifEmpty { " " }
        // the spoken word has its own colour
        val colored: CharSequence = if (p.hiliteFrom >= 0) {
            val sb = android.text.SpannableStringBuilder(text)
            val spans = wordSpans(text)
            for (k in p.hiliteFrom..p.hiliteTo) {
                val r = spans.getOrNull(k) ?: continue
                sb.setSpan(android.text.style.ForegroundColorSpan(p.hiliteColour), r.first, r.last + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            sb
        } else text
        val first = StaticLayout.Builder.obtain(text, 0, text.length, fill, maxWidth).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        var widest = 1f
        for (i in 0 until first.lineCount) widest = maxOf(widest, first.getLineWidth(i))
        val width = ceil(widest).toInt() + 2
        val layoutFill = StaticLayout.Builder.obtain(colored, 0, colored.length, fill, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        val layoutEdge = StaticLayout.Builder.obtain(text, 0, text.length, edge, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        val blur = fontPx * (0.08f + 0.45f * p.shadowBlur.coerceIn(0f, 1f))
        val pad = (fontPx * 0.15f).toInt() + 2 + (if (p.shadow) (blur * 1.6f).toInt() else 0)
        val bmp = Bitmap.createBitmap(width + pad * 2, layoutFill.height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.translate(pad.toFloat(), pad.toFloat())
        if (p.box) {
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.boxColour; alpha = (p.boxAlpha.coerceIn(0f, 1f) * 255f).toInt() }
            canvas.drawRoundRect(-pad * 0.5f, -pad * 0.5f, bmp.width.toFloat() - pad * 1.5f, bmp.height.toFloat() - pad * 1.5f, fontPx * 0.4f, fontPx * 0.4f, boxPaint)
        }
        if (p.shadow) {
            val sh = TextPaint(edge).apply {
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = fontPx * 0.12f
                color = p.shadowColour
                setShadowLayer(blur, fontPx * 0.05f, fontPx * 0.09f, p.shadowColour)
            }
            StaticLayout.Builder.obtain(text, 0, text.length, sh, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build().draw(canvas)
        }
        if (p.edge) layoutEdge.draw(canvas)
        layoutFill.draw(canvas)
        return bmp
    }

    /** An arrow pointing to the right; the pop's angle turns it. */
    /** The ordinary shape (arrow, circle, star ...) of a sticker. Used when an animated one is unknown. */
    fun stickerPlain(p: Pop): Bitmap = if (p.shape != 0) sticker(p.copy(shape = 1)) else arrow(p.copy(shape = 0))

    /** Every drawing of a sticker: one for ordinary ones, several for animated ones such as the traffic light. */
    fun frames(p: Pop): List<Bitmap> {
        if (p.kind == PopKind.ARROW && p.path.isEmpty() && (p.shape == StickerArt.EMOJI || StickerArt.animatedDef(p.shape) != null)) return StickerArt.frames(p)
        return listOf(arrow(p))
    }

    fun arrow(p: Pop): Bitmap {
        if (p.path.isNotEmpty()) return drawing(p)
        if (p.shape == StickerArt.EMOJI || StickerArt.animatedDef(p.shape) != null) return StickerArt.frames(p)[0]
        if (p.shape != 0) return sticker(p)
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

/** A drawing made with a finger, on a transparent picture the shape of the frame. */
private fun drawing(p: Pop): Bitmap {
    val w = 1024
    val h = (w / p.pathAspect.coerceIn(0.3f, 4f)).toInt().coerceIn(64, 2048)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val width = (p.stroke * w).coerceAtLeast(2f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        strokeWidth = width; color = p.colour
    }
    if (p.brush == 2) paint.pathEffect = DashPathEffect(floatArrayOf(1f, width * 2f), 0f)
    val glow = if (p.brush == 1) Paint(paint).apply {
        strokeWidth = width * 2.4f
        maskFilter = BlurMaskFilter(width * 1.3f, BlurMaskFilter.Blur.NORMAL)
        alpha = 170
    } else null
    val strokes = ArrayList<Path>()
    val dots = ArrayList<FloatArray>()
    var path = Path()
    var count = 0
    var lx = 0f
    var ly = 0f
    fun end() {
        if (count == 1) dots.add(floatArrayOf(lx, ly)) else if (count > 1) strokes.add(path)
        path = Path()
        count = 0
    }
    var i = 0
    while (i + 1 < p.path.size) {
        val x = p.path[i]
        val y = p.path[i + 1]
        i += 2
        if (x < 0f) { end(); continue }
        lx = x * w
        ly = y * h
        if (count == 0) path.moveTo(lx, ly) else path.lineTo(lx, ly)
        count++
    }
    end()
    if (glow != null) {
        for (s in strokes) canvas.drawPath(s, glow)
        for (d in dots) canvas.drawPoint(d[0], d[1], glow)
    }
    for (s in strokes) canvas.drawPath(s, paint)
    for (d in dots) canvas.drawPoint(d[0], d[1], paint)
    return bmp
}

/** Ready-made shapes with a dark edge, 256 x 256. */
private fun sticker(p: Pop): Bitmap {
    val s = 256
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.scale(0.85f, 0.85f, 128f, 128f)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = p.colour }
    val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 14f; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND; color = Color.BLACK
    }
    fun both(path: Path) { c.drawPath(path, edge); c.drawPath(path, fill) }
    when (p.shape) {
        1 -> { c.drawCircle(128f, 128f, 104f, edge); c.drawCircle(128f, 128f, 104f, fill) }
        2 -> { val r = RectF(26f, 26f, 230f, 230f); c.drawRoundRect(r, 26f, 26f, edge); c.drawRoundRect(r, 26f, 26f, fill) }
        3 -> {
            val star = Path()
            for (k in 0 until 10) {
                val ang = -Math.PI / 2 + k * Math.PI / 5
                val r = if (k % 2 == 0) 112.0 else 48.0
                val x = (128 + r * Math.cos(ang)).toFloat()
                val y = (132 + r * Math.sin(ang)).toFloat()
                if (k == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            both(star)
        }
        4 -> {
            val heart = Path().apply {
                moveTo(128f, 226f)
                cubicTo(-10f, 130f, 20f, 20f, 128f, 86f)
                cubicTo(236f, 20f, 266f, 130f, 128f, 226f)
                close()
            }
            both(heart)
        }
        5 -> {
            val body = Path().apply { addRoundRect(RectF(14f, 24f, 242f, 176f), 36f, 36f, Path.Direction.CW) }
            val tail = Path().apply { moveTo(70f, 168f); lineTo(52f, 234f); lineTo(126f, 172f); close() }
            c.drawPath(body, edge); c.drawPath(tail, edge)
            c.drawPath(body, fill); c.drawPath(tail, fill)
        }
        6 -> {
            edge.strokeWidth = 62f; fill.style = Paint.Style.STROKE; fill.strokeWidth = 40f; fill.strokeCap = Paint.Cap.ROUND
            c.drawLine(48f, 48f, 208f, 208f, edge); c.drawLine(208f, 48f, 48f, 208f, edge)
            c.drawLine(48f, 48f, 208f, 208f, fill); c.drawLine(208f, 48f, 48f, 208f, fill)
        }
        7 -> {
            val tick = Path().apply { moveTo(40f, 140f); lineTo(100f, 200f); lineTo(216f, 60f) }
            edge.strokeWidth = 62f; fill.style = Paint.Style.STROKE; fill.strokeWidth = 40f; fill.strokeCap = Paint.Cap.ROUND; fill.strokeJoin = Paint.Join.ROUND
            c.drawPath(tick, edge); c.drawPath(tick, fill)
        }
        8 -> {
            edge.strokeWidth = 56f; fill.style = Paint.Style.STROKE; fill.strokeWidth = 32f
            c.drawCircle(128f, 128f, 92f, edge); c.drawCircle(128f, 128f, 92f, fill)
        }
    }
    return bmp
}

/** Where the centre of a corner-stuck pop is, in pixels. [halfW], [halfH] is half its size. */
fun anchorCentre(anchor: Int, halfW: Float, halfH: Float, frameW: Float, frameH: Float): Pair<Float, Float> {
    val m = frameW * 0.03f
    val x = if (anchor == 0 || anchor == 2) m + halfW else frameW - m - halfW
    val y = if (anchor == 0 || anchor == 1) m + halfH else frameH - m - halfH
    return Pair(x, y)
}
