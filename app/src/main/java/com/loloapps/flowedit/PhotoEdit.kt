package com.loloapps.flowedit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.BitmapShader
import android.graphics.Shader
import kotlin.random.Random
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Everything the user changed on one photo. The photo itself is not inside it, so undo and redo are cheap. */
data class PhotoState(
    /** Shape of the canvas: width divided by height. 0 = follow the photo. */
    val ratio: Float = 0f,
    /** The part of the photo that is kept (0..1 of its width and height). */
    val cropL: Float = 0f, val cropT: Float = 0f, val cropR: Float = 1f, val cropB: Float = 1f,
    /** Quarter turns (0..3), mirror, free angle in degrees, zoom, and how far the photo is moved (fractions of the canvas). */
    val quarter: Int = 0, val flipH: Boolean = false, val angle: Float = 0f, val zoom: Float = 1f,
    val panX: Float = 0f, val panY: Float = 0f,
    /** true = the photo covers the whole canvas (the edges are cut); false = the whole photo is shown. */
    val fill: Boolean = false,
    val filter: Int = 0, val filterStrength: Float = 1f,
    val brightness: Float = 0f, val contrast: Float = 1f, val saturation: Float = 1f, val warmth: Float = 0f,
    val sharpness: Float = 0f, val vignette: Float = 0f,
    /** What shows around the photo: a blurred copy of it, or a plain colour. */
    val bgBlur: Boolean = false, val bgBlurAmount: Float = 0.5f, val bgColour: Int = 0xFF000000.toInt(),
    /** How see-through the photo is (1 = solid). */
    val photoOpacity: Float = 1f,
    /** 0 none, 1 blur, 2 pixelate, 3 grain, 4 glow. */
    val effect: Int = 0, val effectAmount: Float = 0.5f,
    /** 0 none, 1 solid border, 2 double border, 3 polaroid. [frameRound] rounds the corners of the whole picture (the corners become see-through). */
    val frameStyle: Int = 0, val frameColour: Int = 0xFFFFFFFF.toInt(), val frameWidth: Float = 0.04f, val frameRound: Float = 0f,
    /** A shape that hides the rest of the picture (index in MaskShape, -1 = none). */
    val maskShape: Int = -1, val maskSize: Float = 0.7f, val maskFeather: Float = 0.05f, val maskInvert: Boolean = false, val maskX: Float = 0.5f, val maskY: Float = 0.5f,
    /** Text, stickers and extra pictures on top of the photo, bottom one first. */
    val layers: List<PhotoLayer> = emptyList()
) {
    val cropped: Boolean get() = cropL > 0.001f || cropT > 0.001f || cropR < 0.999f || cropB < 0.999f
}

/** One piece on top of the photo: text (kind 0), a sticker (kind 1) or another picture (kind 2). x and y are the centre, as a share of the canvas. */
data class PhotoLayer(
    val id: Long,
    val kind: Int,
    val text: String = "Your text",
    val colour: Int = 0xFFFFFFFF.toInt(),
    val font: Int = 0,
    val edge: Boolean = true, val edgeColour: Int = 0xFF000000.toInt(),
    val shadow: Boolean = false,
    val box: Boolean = false, val boxColour: Int = 0xFF000000.toInt(),
    val sticker: Int = 0,
    val uri: String = "",
    val x: Float = 0.5f, val y: Float = 0.5f,
    /** Text: letter size (1 = medium). Sticker and picture: width as a share of the canvas width. */
    val size: Float = 1f,
    val rot: Float = 0f, val opacity: Float = 1f, val flip: Boolean = false
)

object PhotoFilters {
    val names = listOf("None", "Warm", "Cool", "Vivid", "Fade", "Black & white", "Sepia", "Noir", "Vintage", "Dramatic", "Soft", "Negative")

    private fun sat(s: Float) = ColorMatrix().also { it.setSaturation(s) }
    private fun con(c: Float): ColorMatrix {
        val t = 128f * (1f - c)
        return ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f))
    }
    private fun bri(b: Float) = ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, b, 0f, 1f, 0f, 0f, b, 0f, 0f, 1f, 0f, b, 0f, 0f, 0f, 1f, 0f))
    private fun tint(r: Float, g: Float, b: Float) = ColorMatrix(floatArrayOf(r, 0f, 0f, 0f, 0f, 0f, g, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
    private fun chain(vararg m: ColorMatrix): ColorMatrix {
        val out = ColorMatrix()
        for (x in m) out.postConcat(x)
        return out
    }

    private fun preset(i: Int): ColorMatrix? = when (i) {
        1 -> chain(tint(1.1f, 1.0f, 0.88f), bri(6f))
        2 -> chain(tint(0.9f, 1.0f, 1.1f), bri(4f))
        3 -> chain(sat(1.5f), con(1.1f))
        4 -> chain(sat(0.8f), con(0.85f), bri(20f))
        5 -> sat(0f)
        6 -> ColorMatrix(floatArrayOf(0.393f, 0.769f, 0.189f, 0f, 0f, 0.349f, 0.686f, 0.168f, 0f, 0f, 0.272f, 0.534f, 0.131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
        7 -> chain(sat(0f), con(1.4f), bri(-12f))
        8 -> chain(sat(0.7f), tint(1.08f, 1.0f, 0.85f), con(0.9f), bri(12f))
        9 -> chain(con(1.35f), sat(1.2f), bri(-15f))
        10 -> chain(con(0.85f), bri(14f), sat(1.1f))
        11 -> ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f))
        else -> null
    }

    /** The filter on its own, at full strength (for the small preview tiles). */
    fun filterOnly(i: Int): ColorMatrix = preset(i) ?: ColorMatrix()

    /** The filter, then the sliders of the Adjust tool, as one colour matrix. */
    fun colour(st: PhotoState): ColorMatrix {
        val out = ColorMatrix()
        preset(st.filter)?.let { m ->
            val a = m.array
            val id = ColorMatrix().array
            val s = st.filterStrength.coerceIn(0f, 1f)
            val mix = FloatArray(20) { id[it] + (a[it] - id[it]) * s }
            out.postConcat(ColorMatrix(mix))
        }
        if (st.saturation != 1f) out.postConcat(sat(st.saturation))
        if (st.contrast != 1f) out.postConcat(con(st.contrast))
        if (st.brightness != 0f) out.postConcat(bri(st.brightness * 255f))
        if (st.warmth != 0f) out.postConcat(tint(1f + 0.15f * st.warmth, 1f, 1f - 0.15f * st.warmth))
        return out
    }
}

object PhotoRender {
    private fun rotatedSize(w: Float, h: Float, quarter: Int): Pair<Float, Float> = if (quarter % 2 != 0) Pair(h, w) else Pair(w, h)

    /** Width and height of the finished picture. The long side is [maxEdge]. */
    fun canvasSize(src: Bitmap, st: PhotoState, maxEdge: Int): Pair<Int, Int> {
        val cw = max(1f, (st.cropR - st.cropL) * src.width)
        val ch = max(1f, (st.cropB - st.cropT) * src.height)
        val (rw, rh) = rotatedSize(cw, ch, st.quarter)
        val aspect = if (st.ratio > 0f) st.ratio else rw / rh
        val w: Int
        val h: Int
        if (aspect >= 1f) { w = maxEdge; h = (maxEdge / aspect).roundToInt() } else { h = maxEdge; w = (maxEdge * aspect).roundToInt() }
        return Pair(max(2, w), max(2, h))
    }

    /** Draws the finished picture. */
    fun render(src: Bitmap, st: PhotoState, maxEdge: Int, overlays: Map<String, Bitmap> = emptyMap()): Bitmap {
        val (cw, ch) = canvasSize(src, st, maxEdge)
        val x0 = (st.cropL * src.width).toInt().coerceIn(0, src.width - 1)
        val y0 = (st.cropT * src.height).toInt().coerceIn(0, src.height - 1)
        val w0 = ((st.cropR - st.cropL) * src.width).toInt().coerceIn(1, src.width - x0)
        val h0 = ((st.cropB - st.cropT) * src.height).toInt().coerceIn(1, src.height - y0)
        var photo = if (x0 == 0 && y0 == 0 && w0 == src.width && h0 == src.height) src else Bitmap.createBitmap(src, x0, y0, w0, h0)
        val longEdge = max(photo.width, photo.height)
        val limit = maxEdge * 2
        if (longEdge > limit) {
            val k = limit.toFloat() / longEdge
            photo = Bitmap.createScaledBitmap(photo, max(1, (photo.width * k).roundToInt()), max(1, (photo.height * k).roundToInt()), true)
        }
        if (st.sharpness > 0.01f) photo = sharpen(photo, st.sharpness)
        if (st.effect != 0) photo = applyEffect(photo, st)

        val out = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(PhotoFilters.colour(st))
        val pw = photo.width.toFloat()
        val ph = photo.height.toFloat()
        val (rw, rh) = rotatedSize(pw, ph, st.quarter)

        if (st.bgBlur) {
            // a tiny copy drawn big is a soft blur; the smaller the copy, the stronger the blur
            val tinyLong = (96f - st.bgBlurAmount.coerceIn(0f, 1f) * 84f).roundToInt().coerceAtLeast(8)
            val k = tinyLong / max(pw, ph)
            val tiny = Bitmap.createScaledBitmap(photo, max(1, (pw * k).roundToInt()), max(1, (ph * k).roundToInt()), true)
            val m = Matrix()
            m.postTranslate(-tiny.width / 2f, -tiny.height / 2f)
            m.postRotate(st.quarter * 90f)
            if (st.flipH) m.postScale(-1f, 1f)
            val (trw, trh) = rotatedSize(tiny.width.toFloat(), tiny.height.toFloat(), st.quarter)
            val cover = max(cw / trw, ch / trh) * 1.05f
            m.postScale(cover, cover)
            m.postTranslate(cw / 2f, ch / 2f)
            c.drawColor(Color.BLACK)
            c.drawBitmap(tiny, m, paint)
        } else {
            c.drawColor(st.bgColour)
        }

        val m = Matrix()
        m.postTranslate(-pw / 2f, -ph / 2f)
        m.postRotate(st.quarter * 90f)
        if (st.flipH) m.postScale(-1f, 1f)
        val fit = if (st.fill) max(cw / rw, ch / rh) else min(cw / rw, ch / rh)
        val s = fit * st.zoom
        m.postScale(s, s)
        m.postRotate(st.angle)
        m.postTranslate(cw / 2f + st.panX * cw, ch / 2f + st.panY * ch)
        paint.alpha = (st.photoOpacity.coerceIn(0f, 1f) * 255f).roundToInt()
        c.drawBitmap(photo, m, paint)

        if (st.vignette > 0.01f) {
            val v = Paint(Paint.ANTI_ALIAS_FLAG)
            val a = (st.vignette.coerceIn(0f, 1f) * 230f).roundToInt()
            v.shader = RadialGradient(
                cw / 2f, ch / 2f, hypot(cw.toFloat(), ch.toFloat()) / 2f,
                intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(0, 0, 0, 0), Color.argb(a, 0, 0, 0)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, cw.toFloat(), ch.toFloat(), v)
        }

        for (l in st.layers) drawLayer(c, l, cw, ch, overlays)
        drawFrame(c, st, cw, ch)
        if (st.frameRound > 0.005f) {
            val r = st.frameRound.coerceIn(0f, 0.5f) * min(cw, ch)
            val round = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            Canvas(round).drawRoundRect(RectF(0f, 0f, cw.toFloat(), ch.toFloat()), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            c.drawBitmap(round, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        }
        if (st.maskShape in MaskShape.values().indices) {
            val spec = MaskSpec(MaskShape.values()[st.maskShape], st.maskSize, st.maskFeather, st.maskInvert, st.maskX, st.maskY)
            val mask = Masks.make(spec, cw, ch)
            c.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
        }
        return out
    }

    private fun layerBitmap(l: PhotoLayer, cw: Int, overlays: Map<String, Bitmap>): Bitmap? = when (l.kind) {
        0 -> {
            val fonts = PopFont.values()
            PopBitmap.text(
                Pop(
                    id = 0L, kind = PopKind.TEXT, text = l.text.ifEmpty { " " }, colour = l.colour, size = l.size,
                    font = fonts[l.font.coerceIn(0, fonts.size - 1)], box = l.box, boxColour = l.boxColour, edge = l.edge, edgeColour = l.edgeColour,
                    shadow = l.shadow, shadowColour = 0xFF000000.toInt()
                ), cw
            )
        }
        1 -> StickerArt.frames(Pop(id = 0L, kind = PopKind.ARROW, shape = l.sticker)).firstOrNull()
        else -> overlays[l.uri]
    }

    private fun drawLayer(c: Canvas, l: PhotoLayer, cw: Int, ch: Int, overlays: Map<String, Bitmap>) {
        val bmp = layerBitmap(l, cw, overlays) ?: return
        val s = if (l.kind == 0) 1f else l.size * cw / bmp.width
        val m = Matrix()
        m.postTranslate(-bmp.width / 2f, -bmp.height / 2f)
        m.postScale(if (l.flip) -s else s, s)
        m.postRotate(l.rot)
        m.postTranslate(l.x * cw, l.y * ch)
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        p.alpha = (l.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        c.drawBitmap(bmp, m, p)
    }

    private fun drawFrame(c: Canvas, st: PhotoState, w: Int, h: Int) {
        if (st.frameStyle == 0) return
        val t = st.frameWidth.coerceIn(0.005f, 0.2f) * min(w, h)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = st.frameColour
        val wf = w.toFloat()
        val hf = h.toFloat()
        when (st.frameStyle) {
            1 -> {
                p.style = Paint.Style.FILL
                c.drawRect(0f, 0f, wf, t, p)
                c.drawRect(0f, hf - t, wf, hf, p)
                c.drawRect(0f, t, t, hf - t, p)
                c.drawRect(wf - t, t, wf, hf - t, p)
            }
            2 -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = t * 0.45f
                c.drawRect(t * 0.225f, t * 0.225f, wf - t * 0.225f, hf - t * 0.225f, p)
                p.strokeWidth = t * 0.18f
                c.drawRect(t * 0.9f, t * 0.9f, wf - t * 0.9f, hf - t * 0.9f, p)
            }
            else -> {
                p.style = Paint.Style.FILL
                c.drawRect(0f, 0f, wf, t, p)
                c.drawRect(0f, hf - t * 3.2f, wf, hf, p)
                c.drawRect(0f, t, t, hf - t * 3.2f, p)
                c.drawRect(wf - t, t, wf, hf - t * 3.2f, p)
            }
        }
    }

    private fun softScale(src: Bitmap, f: Float): Bitmap {
        val tw = max(2, (src.width / f).roundToInt())
        val th = max(2, (src.height / f).roundToInt())
        val tiny = Bitmap.createScaledBitmap(src, tw, th, true)
        return Bitmap.createScaledBitmap(tiny, src.width, src.height, true)
    }

    val effectNames = listOf("None", "Blur", "Pixelate", "Grain", "Glow")

    private fun applyEffect(src: Bitmap, st: PhotoState): Bitmap {
        val a = st.effectAmount.coerceIn(0f, 1f)
        val w = src.width
        val h = src.height
        return when (st.effect) {
            1 -> softScale(src, 1.5f + a * 30f)
            2 -> {
                val k = 6f + a * 70f
                val tiny = Bitmap.createScaledBitmap(src, max(1, (w / k).roundToInt()), max(1, (h / k).roundToInt()), true)
                Bitmap.createScaledBitmap(tiny, w, h, false)
            }
            3 -> {
                val out = src.copy(Bitmap.Config.ARGB_8888, true)
                val rnd = Random(7)
                val tile = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
                val px = IntArray(256 * 256) { val g = rnd.nextInt(256); (0xFF shl 24) or (g shl 16) or (g shl 8) or g }
                tile.setPixels(px, 0, 256, 0, 0, 256, 256)
                val p = Paint()
                p.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                p.xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
                p.alpha = (a * 0.7f * 255f).roundToInt()
                Canvas(out).drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
                out
            }
            4 -> {
                val out = src.copy(Bitmap.Config.ARGB_8888, true)
                val glow = softScale(src, 8f + a * 24f)
                val p = Paint(Paint.FILTER_BITMAP_FLAG)
                p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                p.alpha = (a * 0.9f * 255f).roundToInt()
                Canvas(out).drawBitmap(glow, 0f, 0f, p)
                out
            }
            else -> src
        }
    }

    /** A small picture showing what a filter does (for the filter tiles). */
    fun filterThumb(src: Bitmap, filter: Int, size: Int = 96): Bitmap {
        val k = size.toFloat() / max(src.width, src.height)
        val small = Bitmap.createScaledBitmap(src, max(1, (src.width * k).roundToInt()), max(1, (src.height * k).roundToInt()), true)
        val out = Bitmap.createBitmap(small.width, small.height, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        p.colorFilter = ColorMatrixColorFilter(PhotoFilters.filterOnly(filter))
        Canvas(out).drawBitmap(small, 0f, 0f, p)
        return out
    }

    /** Makes edges crisper: every pixel is pushed away from the average of its four neighbours. */
    private fun sharpen(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val out = px.copyOf()
        val a = amount.coerceIn(0f, 1f) * 1.1f
        val centre = 1f + 4f * a
        for (y in 1 until h - 1) {
            var i = y * w + 1
            for (x in 1 until w - 1) {
                val c = px[i]
                val l = px[i - 1]
                val r = px[i + 1]
                val u = px[i - w]
                val d = px[i + w]
                val red = ((c shr 16) and 255) * centre - a * (((l shr 16) and 255) + ((r shr 16) and 255) + ((u shr 16) and 255) + ((d shr 16) and 255))
                val green = ((c shr 8) and 255) * centre - a * (((l shr 8) and 255) + ((r shr 8) and 255) + ((u shr 8) and 255) + ((d shr 8) and 255))
                val blue = (c and 255) * centre - a * ((l and 255) + (r and 255) + (u and 255) + (d and 255))
                out[i] = (c and 0xFF000000.toInt()) or (red.toInt().coerceIn(0, 255) shl 16) or (green.toInt().coerceIn(0, 255) shl 8) or blue.toInt().coerceIn(0, 255)
                i++
            }
        }
        val bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bm.setPixels(out, 0, w, 0, 0, w, h)
        return bm
    }
}
