package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** How the project is timed. SRT: every subtitle is a scene. NORMAL: you set the length of each picture. */
enum class ProjectMode(val label: String) { SRT("SRT mode"), NORMAL("Normal mode") }

enum class MaskShape(val label: String) {
    LINE("Line"), BAND("Band"), RECTANGLE("Rectangle"), CIRCLE("Circle"), HEART("Heart"),
    ROUNDED("Rounded"), DROP("Drop"), TRIANGLE("Triangle"), STAR("Star"), HEXAGON("Hexagon")
}

/**
 * A shape that hides the rest of a picture. [size] is how big the shape is (1 = as big as the picture's short side),
 * [feather] softens its edge, [invert] hides the inside instead. [x], [y] is its centre as a share of the picture.
 */
data class MaskSpec(
    val shape: MaskShape = MaskShape.CIRCLE,
    val size: Float = 0.7f,
    val feather: Float = 0.05f,
    val invert: Boolean = false,
    val x: Float = 0.5f,
    val y: Float = 0.5f
)

/** Small changes to the look of a scene picture. */
data class SceneLook(
    val rotate: Float = 0f,
    val flipH: Boolean = false,
    val opacity: Float = 1f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
) {
    val isDefault: Boolean get() = this == SceneLook()
}

object Masks {
    private fun shapePath(spec: MaskSpec, w: Float, h: Float): Path {
        val cx = spec.x * w
        val cy = spec.y * h
        val m = min(w, h) * spec.size
        val s = m / 2f
        val p = Path()
        when (spec.shape) {
            MaskShape.LINE -> p.addRect(RectF(0f, cy - maxOf(2f, h * spec.size * 0.04f), w, cy + maxOf(2f, h * spec.size * 0.04f)), Path.Direction.CW)
            MaskShape.BAND -> p.addRect(RectF(0f, cy - h * spec.size * 0.2f, w, cy + h * spec.size * 0.2f), Path.Direction.CW)
            MaskShape.RECTANGLE -> p.addRect(RectF(cx - w * spec.size / 2f, cy - h * spec.size / 2f, cx + w * spec.size / 2f, cy + h * spec.size / 2f), Path.Direction.CW)
            MaskShape.ROUNDED -> {
                val r = min(w, h) * spec.size * 0.2f
                p.addRoundRect(RectF(cx - w * spec.size / 2f, cy - h * spec.size / 2f, cx + w * spec.size / 2f, cy + h * spec.size / 2f), r, r, Path.Direction.CW)
            }
            MaskShape.CIRCLE -> p.addOval(RectF(cx - s, cy - s, cx + s, cy + s), Path.Direction.CW)
            MaskShape.HEART -> {
                p.moveTo(cx, cy + 0.9f * s)
                p.cubicTo(cx - 1.4f * s, cy, cx - 0.9f * s, cy - 1.0f * s, cx, cy - 0.35f * s)
                p.cubicTo(cx + 0.9f * s, cy - 1.0f * s, cx + 1.4f * s, cy, cx, cy + 0.9f * s)
                p.close()
            }
            MaskShape.DROP -> {
                p.moveTo(cx, cy - s)
                p.cubicTo(cx + 0.15f * s, cy - 0.55f * s, cx + 0.8f * s, cy - 0.05f * s, cx + 0.8f * s, cy + 0.3f * s)
                p.cubicTo(cx + 0.8f * s, cy + 0.8f * s, cx + 0.4f * s, cy + s, cx, cy + s)
                p.cubicTo(cx - 0.4f * s, cy + s, cx - 0.8f * s, cy + 0.8f * s, cx - 0.8f * s, cy + 0.3f * s)
                p.cubicTo(cx - 0.8f * s, cy - 0.05f * s, cx - 0.15f * s, cy - 0.55f * s, cx, cy - s)
                p.close()
            }
            MaskShape.TRIANGLE -> {
                p.moveTo(cx, cy - s)
                p.lineTo(cx + 0.95f * s, cy + 0.8f * s)
                p.lineTo(cx - 0.95f * s, cy + 0.8f * s)
                p.close()
            }
            MaskShape.STAR -> {
                for (i in 0 until 10) {
                    val a = Math.toRadians(-90.0 + i * 36.0)
                    val r = if (i % 2 == 0) s else s * 0.4f
                    val px = cx + (cos(a) * r).toFloat()
                    val py = cy + (sin(a) * r).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
            MaskShape.HEXAGON -> {
                for (i in 0 until 6) {
                    val a = Math.toRadians(-90.0 + i * 60.0)
                    val px = cx + (cos(a) * s).toFloat()
                    val py = cy + (sin(a) * s).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
            }
        }
        return p
    }

    /** A picture of the mask: solid where the picture stays visible, see-through where it is hidden. */
    fun make(spec: MaskSpec, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(2), h.coerceAtLeast(2), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val blur = spec.feather * min(w, h) * 0.25f
        if (blur >= 0.5f) paint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        if (spec.invert) {
            canvas.drawColor(Color.WHITE)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
        canvas.drawPath(shapePath(spec, w.toFloat(), h.toFloat()), paint)
        return bmp
    }

    /** A copy of [src] with everything outside the mask made see-through. */
    fun apply(src: Bitmap, spec: MaskSpec): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val mask = make(spec, out.width, out.height)
        val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        Canvas(out).drawBitmap(mask, 0f, 0f, paint)
        mask.recycle()
        return out
    }
}
