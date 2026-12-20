package com.loloapps.flowedit.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.loloapps.flowedit.Effects
import com.loloapps.flowedit.MaskSpec
import com.loloapps.flowedit.Masks
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.anchorCentre
import com.loloapps.flowedit.PopBitmap
import com.loloapps.flowedit.StickerArt
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.PopMotion
import com.loloapps.flowedit.RenderRequest
import com.loloapps.flowedit.SpriteKind
import com.loloapps.flowedit.TransitionType
import com.loloapps.flowedit.ZoomMode

/** Works out what every single frame of the video looks like. */
class FrameComposer(private val ctx: Context, private val req: RenderRequest, private val painter: QuadPainter) {
    private class Tex(val id: Int, val w: Int, val h: Int)

    private val shaped = req.badge != null
    private val outW = req.width
    private val outH = req.height
    private val cw = outW
    private val fill = req.bg == com.loloapps.flowedit.FitBackground.FILL
    private val ch = outH
    // where the picture of the scene being drawn sits inside the canvas (pixels from the top left)
    private var rectX = 0
    private var rectY = 0
    private var rectW = outW
    private var rectH = outH
    private var isFull = true
    private val blurCache = HashMap<Int, Tex?>()
    private var bgTex: Tex? = null
    private var bgLoaded = false
    private val badgeTex = HashMap<String, Tex?>()
    private val scenes = req.scenes
    private val cache = HashMap<Int, Tex?>()
    private val popCache = HashMap<Long, Pair<Int, Tex?>>()
    private val frameCache = HashMap<Long, Pair<Int, Tex?>>()
    private val maskCache = HashMap<MaskSpec, Tex>()
    private val wobbleMasks = HashMap<com.loloapps.flowedit.Effect, Tex>()
    private var frameAspect = outW.toFloat() / outH
    private val dotTex: Tex
    private val fillTex: Tex
    private val vignetteTex: Tex
    private val artTex = HashMap<com.loloapps.flowedit.SpriteKind, Tex>()

    init {
        painter.sharpness = req.sharpen * 0.8f
        dotTex = fromBitmap(softDot(64))
        fillTex = fromBitmap(Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE) })
        vignetteTex = fromBitmap(softVignette(256))
        for (k in SpriteKind.values()) {
            if (k.ordinal >= SpriteKind.CLOUD.ordinal) artTex[k] = fromBitmap(com.loloapps.flowedit.SpriteArt.forKind(k))
        }
    }

    private fun softDot(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(size / 2f, size / 2f, size / 2f, intArrayOf(Color.WHITE, 0x00FFFFFF), floatArrayOf(0.35f, 1f), Shader.TileMode.CLAMP)
        }
        Canvas(bmp).drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return bmp
    }

    private fun softVignette(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size / 2f, size / 2f, size * 0.72f,
                intArrayOf(0x00FFFFFF, 0x00FFFFFF, Color.WHITE), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
        }
        Canvas(bmp).drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return bmp
    }

    private fun fromBitmap(bmp: Bitmap): Tex {
        val tex = Tex(painter.upload(bmp), bmp.width, bmp.height)
        bmp.recycle()
        return tex
    }

    fun release() {
        cache.values.forEach { it?.let { t -> painter.delete(t.id) } }
        frameCache.values.forEach { it.second?.let { t -> painter.delete(t.id) } }
        frameCache.clear()
        popCache.values.forEach { it.second?.let { t -> painter.delete(t.id) } }
        cache.clear()
        popCache.clear()
        videoCache.values.forEach { painter.delete(it.tex.id) }
        videoCache.clear()
        readers.values.forEach { it.close() }
        readers.clear()
        maskCache.values.forEach { painter.delete(it.id) }
        maskCache.clear()
        wobbleMasks.values.forEach { painter.delete(it.id) }
        wobbleMasks.clear()
        painter.delete(dotTex.id)
        painter.delete(fillTex.id)
        blurCache.values.forEach { it?.let { t -> painter.delete(t.id) } }
        bgTex?.let { painter.delete(it.id) }
        badgeTex.values.forEach { it?.let { t -> painter.delete(t.id) } }
        painter.delete(vignetteTex.id)
        artTex.values.forEach { painter.delete(it.id) }
        artTex.clear()
    }

    // ------------------------------------------------------------ pictures

    private fun decode(uri: String, longSide: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= longSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp: Bitmap = ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val big = maxOf(bmp.width, bmp.height)
            if (big > 2048) {
                val k = 2048f / big
                val scaled = Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true)
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            bmp
        } catch (e: Throwable) {
            null
        }
    }

    private class VTex(val key: Long, val tex: Tex)
    private val videoCache = HashMap<Int, VTex>()
    private val readers = HashMap<Int, com.loloapps.flowedit.VideoFrames.Reader>()

    /** The picture of a video clip at the moment scene [i] shows at time [t]. Clips that are far away are let go. */
    private fun videoTexture(i: Int, t: Long): Tex? {
        val s = scenes[i]
        val clip = s.clip ?: return null
        val src = com.loloapps.flowedit.VideoFrames.sourceMs(clip, t - s.startMs)
        val key = src / 5L
        videoCache[i]?.let { if (it.key == key) return it.tex }
        val reader = readers.getOrPut(i) { com.loloapps.flowedit.VideoFrames.Reader(ctx, clip.uri) }
        val bmp = reader.frameAt(src, maxOf(cw, ch), true) ?: return videoCache[i]?.tex
        val fresh = fromBitmap(bmp)
        videoCache[i]?.let { painter.delete(it.tex.id) }
        videoCache[i] = VTex(key, fresh)
        for (k in videoCache.keys.toList()) {
            if (kotlin.math.abs(k - i) > 1) {
                videoCache.remove(k)?.let { painter.delete(it.tex.id) }
                readers.remove(k)?.close()
            }
        }
        return fresh
    }

    private fun texture(i: Int): Tex? {
        if (cache.containsKey(i)) return cache[i]
        val uri = scenes[i].pictureUri
        val t = if (uri == null) null else decode(uri, maxOf(cw, ch))?.let { fromBitmap(it) }
        cache[i] = t
        return t
    }

    private fun maskTexture(spec: MaskSpec): Tex? {
        maskCache[spec]?.let { return it }
        val w = 640
        val h = (640f * rectH / rectW).toInt().coerceAtLeast(2)
        val t = try { fromBitmap(Masks.make(spec, w, h)) } catch (e: Throwable) { return null }
        maskCache[spec] = t
        return t
    }

    /** A soft-edged cut-out of the drawn line (or of the tilted box) in which the wobble shows. */
    private fun wobbleMask(e: com.loloapps.flowedit.Effect): Tex? {
        wobbleMasks[e]?.let { return it }
        val w = 640
        val h = (640f * ch / cw).toInt().coerceAtLeast(2)
        val t = try {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = Color.WHITE
            paint.maskFilter = android.graphics.BlurMaskFilter(h * 0.012f, android.graphics.BlurMaskFilter.Blur.NORMAL)
            val n = e.brush.size / 2
            if (n >= 1) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = e.brushW * h
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                if (n == 1) {
                    paint.style = Paint.Style.FILL
                    c.drawCircle(e.brush[0] * w, e.brush[1] * h, e.brushW * h / 2f, paint)
                } else {
                    val path = android.graphics.Path()
                    path.moveTo(e.brush[0] * w, e.brush[1] * h)
                    for (k in 1 until n) path.lineTo(e.brush[k * 2] * w, e.brush[k * 2 + 1] * h)
                    c.drawPath(path, paint)
                }
            } else {
                val cs = e.corners()
                val path = android.graphics.Path()
                path.moveTo(cs[0] * w, cs[1] * h)
                path.lineTo(cs[2] * w, cs[3] * h)
                path.lineTo(cs[4] * w, cs[5] * h)
                path.lineTo(cs[6] * w, cs[7] * h)
                path.close()
                paint.style = Paint.Style.FILL
                c.drawPath(path, paint)
            }
            fromBitmap(bmp)
        } catch (ex: Throwable) { return null }
        wobbleMasks[e] = t
        return t
    }

    /** Later drawings of an animated sticker (the traffic light's yellow and green ...). */
    private fun frameTexture(scene: Int, pop: Pop, frame: Int): Tex? {
        val key = pop.id * 8 + frame
        frameCache[key]?.let { return it.second }
        val t = try {
            PopBitmap.frames(pop).getOrNull(frame)?.let { fromBitmap(it) }
        } catch (e: Throwable) {
            null
        }
        frameCache[key] = scene to t
        return t
    }

    private fun popTexture(scene: Int, pop: Pop): Tex? {
        popCache[pop.id]?.let { return it.second }
        val bmp = try {
            when (pop.kind) {
                PopKind.TEXT -> PopBitmap.text(pop, cw)
                PopKind.ARROW -> PopBitmap.arrow(pop)
                PopKind.PICTURE -> pop.imageUri?.let { decode(it, 1024) }?.let { b ->
                    val m = pop.mask
                    if (m == null) b else Masks.apply(b, m).also { b.recycle() }
                }
            }
        } catch (e: Throwable) {
            null
        }
        val t = bmp?.let { fromBitmap(it) }
        popCache[pop.id] = scene to t
        return t
    }

    // ------------------------------------------------------------ timing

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

    // ------------------------------------------------------------ drawing

    private fun drawScene(i: Int, t: Long, alpha: Float, dx: Float = 0f, dy: Float = 0f, extra: Float = 1f, rot: Float = 0f, mx: Float = 1f, my: Float = 1f, maskOverride: Int = 0) {
        val tex = (if (scenes[i].clip != null) videoTexture(i, t) else texture(i)) ?: return
        val s = scenes[i]
        val f = ((t - s.startMs).toFloat() / s.durationMs).coerceIn(0f, 1f)
        val sceneSec = (t - s.startMs) / 1000f
        var shakeX = 0f
        var shakeY = 0f
        var shakeZoom = 1f
        for (e in s.effects) {
            val sh = Effects.shake(e, sceneSec)
            shakeX += sh.first
            shakeY += sh.second
            shakeZoom = maxOf(shakeZoom, sh.third)
        }
        val z = zoomAt(i, f) * extra * shakeZoom
        val imageAspect = tex.w.toFloat() / tex.h
        // Fill the whole frame, cutting off whatever sticks out.
        val sx = if (imageAspect > frameAspect) imageAspect / frameAspect else 1f
        val sy = if (imageAspect > frameAspect) 1f else frameAspect / imageAspect
        val look = s.look
        val filterMix = com.loloapps.flowedit.EffectBank.filterOf(s.effects, sceneSec)
        val adjust = if (look.brightness != 0f || look.contrast != 1f || look.saturation != 1f || filterMix != null) {
            QuadPainter.Adjust(look.brightness, look.contrast, look.saturation, filterMix)
        } else null
        val maskId = if (maskOverride != 0) maskOverride else (s.mask?.let { maskTexture(it)?.id } ?: 0)
        val focusDx = if (fill) -(req.focus / 100f) * (sx * z * mx - 1f).coerceAtLeast(0f) else 0f
        painter.draw(
            tex.id, rectW, rectH, sx * z * mx, sy * z * my, dx + focusDx + shakeX * 2f, dy - shakeY * 2f, alpha * look.opacity,
            tex.w, tex.h, look.rotate + rot, look.flipH, adjust, maskId
        )
    }

    /** Effects and pops of scene [i], drawn on top of the picture. */
    private fun drawOverlays(i: Int, t: Long) {
        val s = scenes[i]
        val sec = (t - s.startMs) / 1000f
        android.opengl.GLES20.glViewport(0, 0, outW, outH)
        val w = cw
        val h = ch
        // wobble box: the part of the picture inside the box jiggles gently
        for (e in s.effects) {
            if (e.type != com.loloapps.flowedit.EffectType.WOBBLE || !Effects.active(e, sec)) continue
            val amp = 0.003f + 0.016f * e.intensity
            val rate = (1.5f + 4f * e.speed) * 6.2832f
            val wm = wobbleMask(e)
            var minX: Float; var maxX: Float; var minY: Float; var maxY: Float
            val nb = e.brush.size / 2
            if (nb >= 1) {
                minX = 1f; maxX = 0f; minY = 1f; maxY = 0f
                for (k in 0 until nb) {
                    minX = minOf(minX, e.brush[k * 2]); maxX = maxOf(maxX, e.brush[k * 2])
                    minY = minOf(minY, e.brush[k * 2 + 1]); maxY = maxOf(maxY, e.brush[k * 2 + 1])
                }
                val ry = e.brushW / 2f + 0.03f
                val rx = ry * h / w
                minX -= rx; maxX += rx; minY -= ry; maxY += ry
            } else {
                val cs = e.corners()
                minX = minOf(minOf(cs[0], cs[2]), minOf(cs[4], cs[6])); maxX = maxOf(maxOf(cs[0], cs[2]), maxOf(cs[4], cs[6]))
                minY = minOf(minOf(cs[1], cs[3]), minOf(cs[5], cs[7])); maxY = maxOf(maxOf(cs[1], cs[3]), maxOf(cs[5], cs[7]))
            }
            val l = (minX * w).toInt().coerceIn(0, w)
            val rr = (maxX * w).toInt().coerceIn(0, w)
            val top = (minY * h).toInt().coerceIn(0, h)
            val bottom = (maxY * h).toInt().coerceIn(0, h)
            if (rr <= l || bottom <= top) continue
            android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_SCISSOR_TEST)
            android.opengl.GLES20.glScissor(l, h - bottom, rr - l, bottom - top)
            android.opengl.GLES20.glViewport(rectX, outH - rectY - rectH, rectW, rectH)
            drawScene(
                i, t, 1f,
                dx = amp * kotlin.math.sin(sec * rate), dy = amp * kotlin.math.cos(sec * rate * 0.83f + 1f),
                extra = 1f + amp * 1.5f * kotlin.math.sin(sec * rate * 1.31f + 2f),
                maskOverride = if (isFull) (wm?.id ?: 0) else 0
            )
            android.opengl.GLES20.glViewport(0, 0, outW, outH)
            android.opengl.GLES20.glDisable(android.opengl.GLES20.GL_SCISSOR_TEST)
        }
        for (e in s.effects) {
            val tint = e.tint
            val r = Color.red(tint) / 255f
            val g = Color.green(tint) / 255f
            val b = Color.blue(tint) / 255f
            for (sp in Effects.sprites(e, sec)) {
                if (e.brush.isNotEmpty() && sp.kind != SpriteKind.FILL && sp.kind != SpriteKind.VIGNETTE && !e.inBrush(sp.x, sp.y)) continue
                val cx = sp.x * w
                val cy = sp.y * h
                when (sp.kind) {
                    SpriteKind.DOT -> {
                        val half = sp.size * h / 2f
                        painter.drawPixels(dotTex.id, w, h, cx, cy, half, half, 0f, sp.alpha, Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f)
                    }
                    SpriteKind.STREAK -> painter.drawPixels(
                        dotTex.id, w, h, cx, cy, sp.size * h / 2f, sp.length * h / 2f, sp.angle, sp.alpha,
                        Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f
                    )
                    SpriteKind.FILL -> {
                        val bm = if (e.areaLimited) wobbleMask(e) else null
                        painter.drawPixels(
                            (bm ?: fillTex).id, w, h, w / 2f, h / 2f, w / 2f, h / 2f, 0f, sp.alpha,
                            Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f
                        )
                    }
                    SpriteKind.VIGNETTE -> {
                        val bm = if (e.areaLimited) wobbleMask(e) else null
                        painter.drawPixels((bm ?: vignetteTex).id, w, h, w / 2f, h / 2f, w / 2f, h / 2f, 0f, sp.alpha, r, g, b)
                    }
                    SpriteKind.BLOCK -> painter.drawPixels(
                        fillTex.id, w, h, cx, cy, sp.size * h / 2f, sp.length * h / 2f, sp.angle, sp.alpha,
                        Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f
                    )
                    SpriteKind.GLOW -> {
                        val half = sp.size * h / 2f
                        android.opengl.GLES20.glBlendFunc(android.opengl.GLES20.GL_ONE, android.opengl.GLES20.GL_ONE)
                        painter.drawPixels(dotTex.id, w, h, cx, cy, half, half, 0f, sp.alpha, Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f)
                        android.opengl.GLES20.glBlendFunc(android.opengl.GLES20.GL_ONE, android.opengl.GLES20.GL_ONE_MINUS_SRC_ALPHA)
                    }
                    else -> {
                        val tex = artTex[sp.kind]
                        if (tex != null) painter.drawPixels(
                            tex.id, w, h, cx, cy, sp.size * h / 2f, sp.length * h / 2f, sp.angle, sp.alpha,
                            Color.red(sp.color) / 255f, Color.green(sp.color) / 255f, Color.blue(sp.color) / 255f
                        )
                    }
                }
            }
        }
        for (pop in s.pops) {
            val look = PopMotion.at(pop, sec) ?: continue
            val frameNo = StickerArt.frameIndex(pop, sec)
            val tex = (if (frameNo == 0) popTexture(i, pop) else frameTexture(i, pop, frameNo)) ?: continue
            val halfW: Float
            val halfH: Float
            if (pop.kind == PopKind.TEXT) {
                halfW = tex.w / 2f * look.scale
                halfH = tex.h / 2f * look.scale
            } else {
                halfW = pop.size * w / 2f * look.scale * look.sx
                halfH = pop.size * w / 2f * look.scale * look.sy * tex.h / tex.w
            }
            var cx = look.x * w
            var cy = look.y * h
            if (pop.anchor >= 0) {
                val c = anchorCentre(pop.anchor, halfW, halfH, w.toFloat(), h.toFloat())
                cx = c.first
                cy = c.second
            }
            painter.drawPixels(tex.id, w, h, cx, cy, halfW, halfH, pop.angle + look.rot, look.alpha)
        }
    }

    /** The scene picture, blurred if a blur effect is active: copies of it, moved a little, are averaged together. */
    private fun drawSceneBlurred(i: Int, t: Long) {
        val sec = (t - scenes[i].startMs) / 1000f
        val plan = com.loloapps.flowedit.EffectBank.blurPlan(scenes[i].effects, sec)
        if (plan == null) { drawScene(i, t, 1f); return }
        for (layer in plan.layers) {
            if (!layer.whole) {
                android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_SCISSOR_TEST)
                val x = rectX + (layer.l * rectW).toInt()
                val y = (outH - rectY - rectH) + ((1f - layer.b) * rectH).toInt()
                android.opengl.GLES20.glScissor(x, y, ((layer.r - layer.l) * rectW).toInt().coerceAtLeast(1), ((layer.b - layer.t) * rectH).toInt().coerceAtLeast(1))
            }
            layer.samples.forEachIndexed { k, sm ->
                drawScene(i, t, if (k == 0) 1f else 1f / (k + 1), dx = sm.dx * 2f, dy = -sm.dy * 2f, extra = sm.zoom, rot = sm.rot)
            }
            if (!layer.whole) android.opengl.GLES20.glDisable(android.opengl.GLES20.GL_SCISSOR_TEST)
        }
    }

    fun draw(t: Long) {
        android.opengl.GLES20.glViewport(0, 0, outW, outH)
        painter.clear()
        val s = sceneAt(t)
        layoutFor(s, t)
        if (!isFull) drawBackdrop(s)
        android.opengl.GLES20.glViewport(rectX, outH - rectY - rectH, rectW, rectH)
        val last = scenes.lastIndex
        var overlayScene = s
        var done = false
        if (s > 0) {
            val d = changeLength(s)
            if (d > 0 && t < scenes[s].startMs + d / 2) {
                val p = smooth((t - (scenes[s].startMs - d / 2)).toFloat() / d)
                blend(s - 1, s, p, scenes[s].transition, t)
                overlayScene = if (p < 0.5f) s - 1 else s
                done = true
            }
        }
        if (!done && s < last) {
            val d = changeLength(s + 1)
            if (d > 0 && t >= scenes[s].endMs - d / 2) {
                val p = smooth((t - (scenes[s].endMs - d / 2)).toFloat() / d)
                blend(s, s + 1, p, scenes[s + 1].transition, t)
                overlayScene = if (p < 0.5f) s else s + 1
                done = true
            }
        }
        if (!done) drawSceneBlurred(s, t)
        drawOverlays(overlayScene, t)
        if (shaped) {
            android.opengl.GLES20.glViewport(0, 0, outW, outH)
            drawBadge(t)
        }
        // Only the neighbours are kept in memory.
        val drop = cache.keys.filter { it < s - 1 || it > s + 1 }
        for (k in drop) {
            cache[k]?.let { painter.delete(it.id) }
            cache.remove(k)
        }
        val dropFrames = frameCache.filter { it.value.first < s - 1 || it.value.first > s + 1 }.keys.toList()
        for (k in dropFrames) {
            frameCache[k]?.second?.let { painter.delete(it.id) }
            frameCache.remove(k)
        }
        val dropPops = popCache.filter { it.value.first < s - 1 || it.value.first > s + 1 }.keys.toList()
        for (k in dropPops) {
            popCache[k]?.second?.let { painter.delete(it.id) }
            popCache.remove(k)
        }
    }

    /**
     * Works out where the picture of scene [i] sits inside the video. A picture that is about the shape of the video fills it;
     * any other shape is shown whole, in the middle, with the background around it. (Fill-screen mode always fills.)
     */
    private fun layoutFor(i: Int, t: Long) {
        val canvasA = outW.toFloat() / outH
        val tex = (if (scenes[i].clip != null) videoTexture(i, t) else texture(i))
        val m = if (tex != null && tex.h > 0) tex.w.toFloat() / tex.h else canvasA
        val off = kotlin.math.abs(kotlin.math.ln((m / canvasA).toDouble()))
        if (fill || off <= 0.2) {
            rectX = 0; rectY = 0; rectW = outW; rectH = outH; isFull = true
        } else {
            var w: Int
            var h: Int
            if (m > canvasA) { w = outW; h = (outW / m).toInt() } else { h = outH; w = (outH * m).toInt() }
            w = (w and 1.inv()).coerceIn(2, outW)
            h = (h and 1.inv()).coerceIn(2, outH)
            rectW = w; rectH = h
            rectX = (outW - w) / 2 and 1.inv()
            rectY = (outH - h) / 2 and 1.inv()
            isFull = false
        }
        frameAspect = rectW.toFloat() / rectH
    }

    /** What fills the space around the picture in a tall or square video. */
    private fun drawBackdrop(i: Int) {
        when (req.bg) {
            com.loloapps.flowedit.FitBackground.BLACK, com.loloapps.flowedit.FitBackground.FILL -> {}
            com.loloapps.flowedit.FitBackground.MIDNIGHT ->
                painter.drawPixels(fillTex.id, outW, outH, outW / 2f, outH / 2f, outW / 2f, outH / 2f, 0f, 1f, 0.09f, 0.067f, 0.184f)
            com.loloapps.flowedit.FitBackground.COLOUR -> {
                val c = req.bgColour
                painter.drawPixels(fillTex.id, outW, outH, outW / 2f, outH / 2f, outW / 2f, outH / 2f, 0f, 1f,
                    ((c shr 16) and 255) / 255f, ((c shr 8) and 255) / 255f, (c and 255) / 255f)
            }
            com.loloapps.flowedit.FitBackground.IMAGE -> {
                if (!bgLoaded) {
                    bgLoaded = true
                    val u = req.bgImage
                    bgTex = if (u == null) null else decode(u, 1024)?.let { fromBitmap(it) }
                }
                val tex = bgTex
                if (tex != null) {
                    val k = maxOf(outW.toFloat() / tex.w, outH.toFloat() / tex.h)
                    painter.drawPixels(tex.id, outW, outH, outW / 2f, outH / 2f, tex.w * k / 2f, tex.h * k / 2f, 0f, 1f, 1f, 1f, 1f)
                }
            }
            com.loloapps.flowedit.FitBackground.BLUR -> {
                val tex = if (blurCache.containsKey(i)) blurCache[i] else {
                    val uri = scenes[i].pictureUri
                    val clipUri = scenes[i].clip?.uri
                    val bmp = if (uri != null) decode(uri, 128) else if (clipUri != null) com.loloapps.flowedit.VideoFrames.thumb(ctx, Uri.parse(clipUri), 128) else null
                    val t = bmp?.let {
                        val tw = 120 - (req.blur.coerceIn(0, 100) * 104 / 100)
                        val k = tw.toFloat() / it.width
                        val small = Bitmap.createScaledBitmap(it, tw, (it.height * k).toInt().coerceAtLeast(2), true)
                        if (small !== it) it.recycle()
                        fromBitmap(small)
                    }
                    blurCache[i] = t
                    t
                }
                if (tex != null) {
                    // cover the whole frame with the tiny picture (smooth upscaling makes the blur)
                    val k = maxOf(outW.toFloat() / tex.w, outH.toFloat() / tex.h)
                    painter.drawPixels(tex.id, outW, outH, outW / 2f, outH / 2f, tex.w * k / 2f, tex.h * k / 2f, 0f, 1f, 0.55f, 0.55f, 0.55f)
                }
            }
        }
        val drop = blurCache.keys.filter { it < i - 1 || it > i + 1 }
        for (k in drop) { blurCache[k]?.let { painter.delete(it.id) }; blurCache.remove(k) }
    }

    /** The part number and the title, in the space above the picture. */
    private fun drawBadge(t: Long) {
        val b = req.badge ?: return
        val bar = if (rectY >= outH * 0.1f) rectY.toFloat() else outH * 0.16f
        val titleSize = minOf(outW * 0.066f, bar * 0.2f)
        if (titleSize < 8f) return
        val labelSize = titleSize * 0.88f
        val maxW = (outW * 0.9f).toInt()
        fun tex(key: String, text: String, size: Float): Tex? = badgeTex.getOrPut(key) {
            try { val bmp = BadgeArt.text(text, maxW, size, b.colour); fromBitmap(bmp) } catch (e: Throwable) { null }
        }
        val labelT = if (b.showLabel) tex("label", "Part " + b.partIndex + " of " + b.partCount, labelSize) else null
        val titleT = if (b.title.isNotBlank()) tex("title", b.title, titleSize) else null
        val rel = t - scenes[0].startMs
        var titleAlpha = 1f
        if (b.titleSec > 0) {
            val end = b.titleSec * 1000L
            titleAlpha = if (rel >= end) 0f else if (rel > end - 400) (end - rel) / 400f else 1f
        }
        val hT = titleT?.h ?: 0
        val hL = labelT?.h ?: 0
        val n = (if (titleT != null) 1 else 0) + (if (labelT != null) 1 else 0)
        if (n == 0) return
        val gap = (bar - hT - hL) / (n + 1f)
        var y = gap
        if (titleT != null) {
            if (titleAlpha > 0f) painter.drawPixels(titleT.id, outW, outH, outW / 2f, y + hT / 2f, titleT.w / 2f, hT / 2f, 0f, titleAlpha)
            y += hT + gap
        }
        if (labelT != null) {
            val ly = if (titleT == null) bar / 2f - hL / 2f else y
            painter.drawPixels(labelT.id, outW, outH, outW / 2f, ly + hL / 2f, labelT.w / 2f, hL / 2f, 0f, 1f)
        }
    }

    /** Draws scene [i] only inside a rectangle given as fractions of the frame (0..1, from the top left). */
    private fun drawPart(i: Int, t: Long, x0: Float, y0: Float, x1: Float, y1: Float, dx: Float = 0f) {
        val w = rectW
        val h = rectH
        val l = (x0 * w).toInt().coerceIn(0, w)
        val r = (x1 * w).toInt().coerceIn(0, w)
        val top = (y0 * h).toInt().coerceIn(0, h)
        val bottom = (y1 * h).toInt().coerceIn(0, h)
        if (r <= l || bottom <= top) return
        android.opengl.GLES20.glEnable(android.opengl.GLES20.GL_SCISSOR_TEST)
        android.opengl.GLES20.glScissor(rectX + l, outH - rectY - bottom, r - l, bottom - top)
        drawScene(i, t, 1f, dx = dx)
        android.opengl.GLES20.glDisable(android.opengl.GLES20.GL_SCISSOR_TEST)
    }

    private fun colourOver(r: Float, g: Float, b: Float, alpha: Float) {
        val w = rectW
        val h = rectH
        painter.drawPixels(fillTex.id, w, h, w / 2f, h / 2f, w / 2f, h / 2f, 0f, alpha.coerceIn(0f, 1f), r, g, b)
    }

    private fun bounceOut(x: Float): Float {
        val n1 = 7.5625f
        val d1 = 2.75f
        return when {
            x < 1f / d1 -> n1 * x * x
            x < 2f / d1 -> { val y = x - 1.5f / d1; n1 * y * y + 0.75f }
            x < 2.5f / d1 -> { val y = x - 2.25f / d1; n1 * y * y + 0.9375f }
            else -> { val y = x - 2.625f / d1; n1 * y * y + 0.984375f }
        }
    }

    private fun blend(from: Int, to: Int, p: Float, type: TransitionType, t: Long) {
        when (type) {
            TransitionType.FADE -> { drawScene(from, t, 1f); drawScene(to, t, p) }
            TransitionType.FADE_BLACK, TransitionType.FADE_WHITE -> {
                val c = if (type == TransitionType.FADE_BLACK) 0f else 1f
                if (p < 0.5f) { drawScene(from, t, 1f); colourOver(c, c, c, p * 2f) }
                else { drawScene(to, t, 1f); colourOver(c, c, c, 2f - p * 2f) }
            }
            TransitionType.FLASH -> {
                if (p < 0.5f) drawScene(from, t, 1f) else drawScene(to, t, 1f)
                colourOver(1f, 1f, 1f, 1f - kotlin.math.abs(p - 0.5f) * 2f)
            }
            // both pictures move together
            TransitionType.SLIDE_LEFT -> { drawScene(from, t, 1f, dx = -2f * p); drawScene(to, t, 1f, dx = 2f - 2f * p) }
            TransitionType.SLIDE_RIGHT -> { drawScene(from, t, 1f, dx = 2f * p); drawScene(to, t, 1f, dx = -2f + 2f * p) }
            TransitionType.SLIDE_UP -> { drawScene(from, t, 1f, dy = 2f * p); drawScene(to, t, 1f, dy = -2f + 2f * p) }
            TransitionType.SLIDE_DOWN -> { drawScene(from, t, 1f, dy = -2f * p); drawScene(to, t, 1f, dy = 2f - 2f * p) }
            // the new picture slides over the old one
            TransitionType.COVER_LEFT -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dx = 2f - 2f * p) }
            TransitionType.COVER_RIGHT -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dx = -2f + 2f * p) }
            TransitionType.COVER_UP -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dy = -2f + 2f * p) }
            TransitionType.COVER_DOWN -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dy = 2f - 2f * p) }
            // the old picture slides away and shows the new one underneath
            TransitionType.REVEAL_LEFT -> { drawScene(to, t, 1f); drawScene(from, t, 1f, dx = -2f * p) }
            TransitionType.REVEAL_RIGHT -> { drawScene(to, t, 1f); drawScene(from, t, 1f, dx = 2f * p) }
            TransitionType.REVEAL_UP -> { drawScene(to, t, 1f); drawScene(from, t, 1f, dy = 2f * p) }
            TransitionType.REVEAL_DOWN -> { drawScene(to, t, 1f); drawScene(from, t, 1f, dy = -2f * p) }
            TransitionType.ZOOM -> { drawScene(from, t, 1f); drawScene(to, t, p, extra = 1.35f - 0.35f * p) }
            TransitionType.ZOOM_OUT -> { drawScene(to, t, 1f); drawScene(from, t, 1f - p, extra = 1f + 0.5f * p) }
            TransitionType.ZOOM_THROUGH -> { drawScene(from, t, 1f, extra = 1f + 0.8f * p); drawScene(to, t, p, extra = 0.8f + 0.2f * p) }
            TransitionType.PULL_BACK -> { drawScene(to, t, 1f); drawScene(from, t, 1f - p, extra = 1f - 0.5f * p) }
            TransitionType.SPIN -> { drawScene(from, t, 1f); drawScene(to, t, p, extra = 0.4f + 0.6f * p, rot = -180f * (1f - p)) }
            TransitionType.SPIN_OUT -> { drawScene(to, t, 1f); drawScene(from, t, 1f - p, extra = 1f - 0.6f * p, rot = 180f * p) }
            TransitionType.FLIP_H -> {
                if (p < 0.5f) drawScene(from, t, 1f, mx = (1f - p * 2f).coerceAtLeast(0.001f))
                else drawScene(to, t, 1f, mx = ((p - 0.5f) * 2f).coerceAtLeast(0.001f))
            }
            TransitionType.FLIP_V -> {
                if (p < 0.5f) drawScene(from, t, 1f, my = (1f - p * 2f).coerceAtLeast(0.001f))
                else drawScene(to, t, 1f, my = ((p - 0.5f) * 2f).coerceAtLeast(0.001f))
            }
            // wipes: the new picture is shown through a growing window
            TransitionType.WIPE_LEFT -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 0f, p, 1f) }
            TransitionType.WIPE_RIGHT -> { drawScene(from, t, 1f); drawPart(to, t, 1f - p, 0f, 1f, 1f) }
            TransitionType.WIPE_UP -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 1f - p, 1f, 1f) }
            TransitionType.WIPE_DOWN -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 0f, 1f, p) }
            TransitionType.SPLIT_H -> { drawScene(from, t, 1f); drawPart(to, t, 0.5f - p / 2f, 0f, 0.5f + p / 2f, 1f) }
            TransitionType.SPLIT_V -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 0.5f - p / 2f, 1f, 0.5f + p / 2f) }
            TransitionType.CLOSE_H -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 0f, p / 2f, 1f); drawPart(to, t, 1f - p / 2f, 0f, 1f, 1f) }
            TransitionType.CLOSE_V -> { drawScene(from, t, 1f); drawPart(to, t, 0f, 0f, 1f, p / 2f); drawPart(to, t, 0f, 1f - p / 2f, 1f, 1f) }
            TransitionType.BLINDS_H -> {
                drawScene(from, t, 1f)
                val n = 8
                for (k in 0 until n) drawPart(to, t, k / n.toFloat(), 0f, k / n.toFloat() + p / n, 1f)
            }
            TransitionType.BLINDS_V -> {
                drawScene(from, t, 1f)
                val n = 6
                for (k in 0 until n) drawPart(to, t, 0f, k / n.toFloat(), 1f, k / n.toFloat() + p / n)
            }
            TransitionType.CHECKER -> {
                drawScene(from, t, 1f)
                val cols = 6
                val rows = 4
                for (r in 0 until rows) for (c in 0 until cols) {
                    val order = (r + c) / (rows + cols - 2f)
                    val q = ((p - order * 0.5f) / 0.5f).coerceIn(0f, 1f)
                    if (q > 0f) drawPart(to, t, c / cols.toFloat(), r / rows.toFloat(), c / cols.toFloat() + q / cols, (r + 1f) / rows)
                }
            }
            TransitionType.BOUNCE -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dy = -2f * (1f - bounceOut(p))) }
            TransitionType.GLITCH -> {
                val strips = 10
                for (k in 0 until strips) {
                    val th = ((k * 7 + 3) % strips) / strips.toFloat()
                    val showTo = p > th * 0.8f + 0.1f
                    val jitter = if (p > 0.15f && p < 0.85f) 0.12f * kotlin.math.sin((k * 13 + (p * 40f).toInt() * 7).toDouble()).toFloat() else 0f
                    drawPart(if (showTo) to else from, t, 0f, k / strips.toFloat(), 1f, (k + 1f) / strips, dx = jitter)
                }
            }
            TransitionType.SHAKE -> {
                val wob = kotlin.math.sin((p * 60f).toDouble()).toFloat() * 0.05f * (1f - kotlin.math.abs(p - 0.5f) * 2f)
                if (p < 0.5f) drawScene(from, t, 1f, dx = wob, extra = 1f + 0.3f * p) else drawScene(to, t, 1f, dx = wob, extra = 1.15f - 0.3f * (p - 0.5f))
            }
            TransitionType.CUT -> drawScene(if (p < 0.5f) from else to, t, 1f)
            TransitionType.BOUNCE_L -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dx = 2f * (1f - bounceOut(p))) }
            TransitionType.BOUNCE_R -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dx = -2f * (1f - bounceOut(p))) }
            TransitionType.DROP -> { drawScene(from, t, 1f); drawScene(to, t, 1f, dy = 2f * (1f - bounceOut(p))) }
            // squeeze pushes: one picture is squashed against an edge while the other grows from the opposite edge
            TransitionType.CUBE_LEFT -> {
                drawScene(from, t, 1f, dx = -p, mx = (1f - p).coerceAtLeast(0.001f))
                drawScene(to, t, 1f, dx = 1f - p, mx = p.coerceAtLeast(0.001f))
            }
            TransitionType.CUBE_RIGHT -> {
                drawScene(from, t, 1f, dx = p, mx = (1f - p).coerceAtLeast(0.001f))
                drawScene(to, t, 1f, dx = p - 1f, mx = p.coerceAtLeast(0.001f))
            }
            TransitionType.CUBE_UP -> {
                drawScene(from, t, 1f, dy = p, my = (1f - p).coerceAtLeast(0.001f))
                drawScene(to, t, 1f, dy = p - 1f, my = p.coerceAtLeast(0.001f))
            }
            TransitionType.CUBE_DOWN -> {
                drawScene(from, t, 1f, dy = -p, my = (1f - p).coerceAtLeast(0.001f))
                drawScene(to, t, 1f, dy = 1f - p, my = p.coerceAtLeast(0.001f))
            }
            TransitionType.PUSH_FADE -> { drawScene(from, t, 1f - p, dx = -p); drawScene(to, t, p, dx = 1f - p) }
            TransitionType.ZOOM_SLIDE_L -> {
                drawScene(from, t, 1f, dx = -2f * p, extra = 1f - 0.3f * p)
                drawScene(to, t, 1f, dx = 2f - 2f * p, extra = 0.7f + 0.3f * p)
            }
            TransitionType.ZOOM_SLIDE_R -> {
                drawScene(from, t, 1f, dx = 2f * p, extra = 1f - 0.3f * p)
                drawScene(to, t, 1f, dx = -2f + 2f * p, extra = 0.7f + 0.3f * p)
            }
            TransitionType.SPIN_SLIDE -> {
                drawScene(from, t, 1f, dx = -2f * p, rot = -90f * p)
                drawScene(to, t, 1f, dx = 2f - 2f * p, rot = 90f * (1f - p))
            }
            // diagonal staircases: columns reveal one after another
            TransitionType.DIAG_TL, TransitionType.DIAG_TR, TransitionType.DIAG_BL, TransitionType.DIAG_BR -> {
                drawScene(from, t, 1f)
                val n = 16
                val fromTop = type == TransitionType.DIAG_TL || type == TransitionType.DIAG_TR
                val fromLeft = type == TransitionType.DIAG_TL || type == TransitionType.DIAG_BL
                for (c in 0 until n) {
                    val order = (if (fromLeft) c else n - 1 - c) / (n - 1f)
                    val q = (p * 1.5f - 0.5f * order).coerceIn(0f, 1f)
                    if (q <= 0f) continue
                    if (fromTop) drawPart(to, t, c / n.toFloat(), 0f, (c + 1f) / n, q)
                    else drawPart(to, t, c / n.toFloat(), 1f - q, (c + 1f) / n, 1f)
                }
            }
            TransitionType.BOX_OPEN -> { drawScene(from, t, 1f); drawPart(to, t, 0.5f - p / 2f, 0.5f - p / 2f, 0.5f + p / 2f, 0.5f + p / 2f) }
            TransitionType.BOX_CLOSE -> {
                drawScene(to, t, 1f)
                val q = 1f - p
                drawPart(from, t, 0.5f - q / 2f, 0.5f - q / 2f, 0.5f + q / 2f, 0.5f + q / 2f)
            }
            TransitionType.TILES -> {
                drawScene(from, t, 1f)
                val cols = 8
                val rows = 5
                for (r in 0 until rows) for (c in 0 until cols) {
                    val th = ((r * 7 + c * 13 + r * c * 3) % 40) / 40f * 0.85f
                    if (p > th) drawPart(to, t, c / cols.toFloat(), r / rows.toFloat(), (c + 1f) / cols, (r + 1f) / rows)
                }
            }
            TransitionType.BARCODE -> {
                drawScene(from, t, 1f)
                val n = 24
                for (k in 0 until n) {
                    val th = ((k * 7) % n) / n.toFloat() * 0.6f
                    val q = ((p - th) / 0.4f).coerceIn(0f, 1f)
                    if (q > 0f) drawPart(to, t, k / n.toFloat(), 0f, (k + 1f) / n, q)
                }
            }
            TransitionType.STRIPES_H -> {
                drawScene(from, t, 1f)
                val n = 8
                for (k in 0 until n) drawPart(to, t, 0f, k / n.toFloat(), 1f, (k + 1f) / n, dx = (if (k % 2 == 0) -2f else 2f) * (1f - p))
            }
            TransitionType.STRIPES_V -> {
                drawScene(from, t, 1f)
                val n = 10
                for (k in 0 until n) {
                    if (k % 2 == 0) drawPart(to, t, k / n.toFloat(), 0f, (k + 1f) / n, p)
                    else drawPart(to, t, k / n.toFloat(), 1f - p, (k + 1f) / n, 1f)
                }
            }
            TransitionType.STAIRS_H -> {
                drawScene(from, t, 1f)
                val n = 8
                for (r in 0 until n) {
                    val q = (p * 1.6f - 0.6f * r / (n - 1f)).coerceIn(0f, 1f)
                    if (q > 0f) drawPart(to, t, 0f, r / n.toFloat(), q, (r + 1f) / n)
                }
            }
            TransitionType.STAIRS_V -> {
                drawScene(from, t, 1f)
                val n = 10
                for (c in 0 until n) {
                    val q = (p * 1.6f - 0.6f * c / (n - 1f)).coerceIn(0f, 1f)
                    if (q > 0f) drawPart(to, t, c / n.toFloat(), 0f, (c + 1f) / n, q)
                }
            }
            TransitionType.SOFT_ZOOM -> { drawScene(to, t, 1f); drawScene(from, t, 1f - p, extra = 1f + 0.25f * p) }
            TransitionType.DOUBLE_FLASH -> {
                if (p < 0.5f) drawScene(from, t, 1f) else drawScene(to, t, 1f)
                val a = if (p < 0.5f) 1f - kotlin.math.abs(p - 0.25f) * 4f else 1f - kotlin.math.abs(p - 0.75f) * 4f
                colourOver(1f, 1f, 1f, a.coerceIn(0f, 1f))
            }
            TransitionType.DIP_GOLD, TransitionType.DIP_RED, TransitionType.DIP_BLUE -> {
                val r = if (type == TransitionType.DIP_GOLD) 1f else if (type == TransitionType.DIP_RED) 0.9f else 0.1f
                val g = if (type == TransitionType.DIP_GOLD) 0.78f else if (type == TransitionType.DIP_RED) 0.05f else 0.3f
                val b = if (type == TransitionType.DIP_GOLD) 0.25f else if (type == TransitionType.DIP_RED) 0.05f else 0.9f
                if (p < 0.5f) { drawScene(from, t, 1f); colourOver(r, g, b, p * 2f) }
                else { drawScene(to, t, 1f); colourOver(r, g, b, 2f - p * 2f) }
            }
        }
    }
}
