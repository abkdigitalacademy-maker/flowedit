package com.loloapps.flowedit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.loloapps.flowedit.Effect
import com.loloapps.flowedit.Effects
import com.loloapps.flowedit.Pop
import com.loloapps.flowedit.PopBitmap
import com.loloapps.flowedit.StickerArt
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.PopMotion
import com.loloapps.flowedit.MaskSpec
import com.loloapps.flowedit.Masks
import com.loloapps.flowedit.SceneLook
import com.loloapps.flowedit.SpriteKind
import com.loloapps.flowedit.anchorCentre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pop's picture, made in the background. For text it is sized for a frame [frameW] pixels wide. */
@Composable
private fun rememberPopBitmap(pop: Pop, frameW: Int): List<ImageBitmap> {
    val ctx = LocalContext.current
    val state = produceState<List<ImageBitmap>>(emptyList(), pop.kind, pop.text, pop.colour, pop.size, pop.imageUri, pop.mask, frameW, pop.font, pop.box, pop.edge, pop.shape, pop.path, pop.stroke, pop.pathAspect, pop.brush) {
        value = withContext(Dispatchers.Default) {
            try {
                val made = when (pop.kind) {
                    PopKind.TEXT -> if (frameW > 0) PopBitmap.text(pop, frameW) else null
                    PopKind.ARROW -> null
                    PopKind.PICTURE -> pop.imageUri?.let { decodePicture(ctx, android.net.Uri.parse(it), 1024) }?.let { b ->
                        val m = pop.mask
                        if (m == null) b else Masks.apply(b, m)
                    }
                }
                if (pop.kind == PopKind.ARROW) PopBitmap.frames(pop).map { it.asImageBitmap() }
                else listOfNotNull(made?.asImageBitmap())
            } catch (e: Throwable) {
                emptyList()
            }
        }
    }
    return state.value
}

/**
 * The scene picture with its effects and pops on top, as they look [tSec] seconds into the scene.
 * It uses the same math as the finished video. If [onDrag] / [onPinch] are given, the user can move and resize things on it.
 */
@Composable
fun LivePreview(
    pictureUri: String?,
    effects: List<Effect>,
    pops: List<Pop>,
    tSec: Float,
    modifier: Modifier = Modifier,
    onDrag: ((Float, Float) -> Unit)? = null,
    onPinch: ((Float) -> Unit)? = null,
    look: SceneLook = SceneLook(),
    mask: MaskSpec? = null,
    videoFrame: androidx.compose.ui.graphics.ImageBitmap? = null,
    onBoxes: ((List<PopBox>) -> Unit)? = null
) {
    var frame = IntSize.Zero
    val sizeState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(IntSize.Zero) }
    frame = sizeState.value
    val dragNow by rememberUpdatedState(onDrag)
    val pinchNow by rememberUpdatedState(onPinch)

    var shakeX = 0f
    var shakeY = 0f
    var shakeZoom = 1f
    for (e in effects) {
        val s = Effects.shake(e, tSec)
        shakeX += s.first; shakeY += s.second; shakeZoom = maxOf(shakeZoom, s.third)
    }
    val frameSets = pops.map { pop -> key(pop.id) { rememberPopBitmap(pop, frame.width) } }
    val bitmaps = pops.mapIndexed { i, pop ->
        val set = frameSets[i]
        if (set.isEmpty()) null else set[StickerArt.frameIndex(pop, tSec).coerceIn(0, set.size - 1)]
    }
    if (onBoxes != null && frame.width > 0) {
        val fw = frame.width.toFloat()
        val fh = frame.height.toFloat()
        val boxes = ArrayList<PopBox>()
        pops.forEachIndexed { i, pop ->
            val look = PopMotion.at(pop, tSec) ?: return@forEachIndexed
            val bmp = bitmaps.getOrNull(i) ?: return@forEachIndexed
            val bw: Float
            val bh: Float
            if (pop.kind == PopKind.TEXT) { bw = bmp.width * look.scale; bh = bmp.height * look.scale }
            else { bw = pop.size * fw * look.scale; bh = bw * bmp.height / bmp.width }
            var bx = look.x * fw
            var by = look.y * fh
            if (pop.anchor >= 0) { val c = anchorCentre(pop.anchor, bw / 2f, bh / 2f, fw, fh); bx = c.first; by = c.second }
            boxes.add(PopBox(pop.id, bx, by, bw, bh, pop.angle))
        }
        androidx.compose.runtime.SideEffect { onBoxes(boxes) }
    }

    Box(
        modifier
            .background(Color.Black)
            .onSizeChanged { sizeState.value = it }
            .then(
                if (onDrag == null && onPinch == null) Modifier
                else Modifier.pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (size.width > 0 && size.height > 0) dragNow?.invoke(pan.x / size.width, pan.y / size.height)
                        if (zoom != 1f) pinchNow?.invoke(zoom)
                    }
                }
            )
    ) {
        val maskImage = androidx.compose.runtime.remember(mask) {
            mask?.let { Masks.make(it, 640, 360).asImageBitmap() }
        }
        val lookOnly = androidx.compose.runtime.remember(look.brightness, look.contrast, look.saturation) { lookMatrix(look) }
        val colourMatrix = mergeFilter(lookOnly, com.loloapps.flowedit.EffectBank.filterOf(effects, tSec))
        val blurPlan = com.loloapps.flowedit.EffectBank.blurPlan(effects, tSec)
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (maskImage != null) {
                        drawImage(maskImage, dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)), blendMode = BlendMode.DstIn)
                    }
                }
        ) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        translationX = shakeX * size.width
                        translationY = shakeY * size.height
                        scaleX = shakeZoom * (if (look.flipH) -1f else 1f)
                        scaleY = shakeZoom
                        rotationZ = look.rotate
                        alpha = look.opacity.coerceIn(0f, 1f)
                    }
                    .drawWithContent {
                        val cm = colourMatrix
                        if (cm == null) drawContent()
                        else drawIntoCanvas { canvas ->
                            val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix(cm)) }
                            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
                            drawContent()
                            canvas.restore()
                        }
                    }
            ) {
                val picture: @Composable () -> Unit = {
                    if (videoFrame != null) {
                        androidx.compose.foundation.Image(bitmap = videoFrame, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    } else {
                        PictureView(pictureUri, Modifier.fillMaxSize(), maxPx = 1280, scale = ContentScale.Fit)
                    }
                }
                if (blurPlan == null) {
                    picture()
                } else {
                    // a blur is copies of the picture, moved a little and averaged together (the video does the same)
                    blurPlan.layers.forEach { layer ->
                        Box(
                            Modifier.fillMaxSize().drawWithContent {
                                if (layer.whole) drawContent()
                                else clipRect(left = size.width * layer.l, top = size.height * layer.t, right = size.width * layer.r, bottom = size.height * layer.b) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        ) {
                            layer.samples.forEachIndexed { k, sm ->
                                Box(
                                    Modifier.fillMaxSize().graphicsLayer {
                                        translationX = sm.dx * size.width
                                        translationY = sm.dy * size.height
                                        scaleX = sm.zoom
                                        scaleY = sm.zoom
                                        rotationZ = sm.rot
                                        alpha = 1f / (k + 1)
                                    }
                                ) { picture() }
                            }
                        }
                    }
                }
            }
        }
        val art = spriteArtImages
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (e in effects) {
                for (sp in Effects.sprites(e, tSec)) {
                    if (e.brush.isNotEmpty() && sp.kind != SpriteKind.FILL && sp.kind != SpriteKind.VIGNETTE && !e.inBrush(sp.x, sp.y)) continue
                    val color = Color(sp.color).copy(alpha = sp.alpha.coerceIn(0f, 1f))
                    val c = Offset(sp.x * w, sp.y * h)
                    when (sp.kind) {
                        SpriteKind.DOT -> {
                            val rad = sp.size * h / 2f
                            if (rad > 14f) drawCircle(
                                Brush.radialGradient(listOf(color, color.copy(alpha = color.alpha * 0.5f), Color.Transparent), center = c, radius = rad),
                                radius = rad, center = c
                            ) else drawCircle(color, radius = rad, center = c)
                        }
                        SpriteKind.GLOW -> {
                            val rad = (sp.size * h / 2f).coerceAtLeast(1f)
                            drawCircle(
                                Brush.radialGradient(listOf(color, Color.Transparent), center = c, radius = rad),
                                radius = rad, center = c, blendMode = androidx.compose.ui.graphics.BlendMode.Plus
                            )
                        }
                        SpriteKind.BLOCK -> rotate(sp.angle, pivot = c) {
                            drawRect(color, topLeft = Offset(c.x - sp.size * h / 2f, c.y - sp.length * h / 2f), size = androidx.compose.ui.geometry.Size((sp.size * h).coerceAtLeast(1f), (sp.length * h).coerceAtLeast(1f)))
                        }
                        SpriteKind.STREAK -> rotate(sp.angle, pivot = c) {
                            drawLine(color, Offset(c.x, c.y - sp.length * h / 2f), Offset(c.x, c.y + sp.length * h / 2f), strokeWidth = (sp.size * h).coerceAtLeast(1f))
                        }
                        SpriteKind.FILL -> if (!e.areaLimited) drawRect(color) else brushed(e, w, h) { drawRect(color) }
                        SpriteKind.VIGNETTE -> if (e.areaLimited) brushed(e, w, h) { drawRect(color) } else drawRect(
                            Brush.radialGradient(
                                0f to Color.Transparent, 0.5f to Color.Transparent, 1f to color,
                                center = Offset(w / 2f, h / 2f), radius = maxOf(w, h) * 0.72f
                            )
                        )
                        else -> {
                            val img = art[sp.kind]
                            if (img != null) {
                                val dw = sp.size * h
                                val dh = sp.length * h
                                rotate(sp.angle, pivot = c) {
                                    drawImage(
                                        img, srcOffset = androidx.compose.ui.unit.IntOffset.Zero, srcSize = androidx.compose.ui.unit.IntSize(img.width, img.height),
                                        dstOffset = androidx.compose.ui.unit.IntOffset((c.x - dw / 2f).toInt(), (c.y - dh / 2f).toInt()),
                                        dstSize = androidx.compose.ui.unit.IntSize(dw.toInt().coerceAtLeast(1), dh.toInt().coerceAtLeast(1)),
                                        alpha = sp.alpha.coerceIn(0f, 1f),
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(sp.color).copy(alpha = 1f), androidx.compose.ui.graphics.BlendMode.Modulate)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            pops.forEachIndexed { i, pop ->
                val look = PopMotion.at(pop, tSec) ?: return@forEachIndexed
                val bmp = bitmaps.getOrNull(i) ?: return@forEachIndexed
                val dw: Float
                val dh: Float
                if (pop.kind == PopKind.TEXT) {
                    dw = bmp.width * look.scale
                    dh = bmp.height * look.scale
                } else {
                    dw = pop.size * w * look.scale * look.sx
                    dh = pop.size * w * look.scale * look.sy * bmp.height / bmp.width
                }
                var px = look.x * w
                var py = look.y * h
                if (pop.anchor >= 0) {
                    val c = anchorCentre(pop.anchor, dw / 2f, dh / 2f, w, h)
                    px = c.first
                    py = c.second
                }
                withTransform({
                    translate(px, py)
                    rotate(pop.angle + look.rot, Offset.Zero)
                }) {
                    drawImage(
                        bmp, dstOffset = IntOffset((-dw / 2f).toInt(), (-dh / 2f).toInt()),
                        dstSize = IntSize(dw.toInt().coerceAtLeast(1), dh.toInt().coerceAtLeast(1)), alpha = look.alpha.coerceIn(0f, 1f)
                    )
                }
            }
        }
    }
}

/** The colour changes of a look as a 4 x 5 colour matrix, or null if nothing changes. Same maths as the video. */
private fun lookMatrix(l: SceneLook): FloatArray? {
    if (l.brightness == 0f && l.contrast == 1f && l.saturation == 1f) return null
    val c = l.contrast
    val s = l.saturation
    val lr = 0.299f
    val lg = 0.587f
    val lb = 0.114f
    val t = 255f * (0.5f * (1f - c) + l.brightness)
    return floatArrayOf(
        c * (lr + s * (1f - lr)), c * lg * (1f - s), c * lb * (1f - s), 0f, t,
        c * lr * (1f - s), c * (lg + s * (1f - lg)), c * lb * (1f - s), 0f, t,
        c * lr * (1f - s), c * lg * (1f - s), c * (lb + s * (1f - lb)), 0f, t,
        0f, 0f, 0f, 1f, 0f
    )
}


/** Draws [block] only where the effect's finger-drawn area is (a stroke of the drawn line). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.brushed(e: Effect, w: Float, h: Float, block: () -> Unit) {
    drawIntoCanvas { it.saveLayer(Rect(0f, 0f, w, h), Paint()) }
    block()
    val n = e.brush.size / 2
    val bw = (e.brushW * h).coerceAtLeast(2f)
    if (n == 1) {
        drawCircle(Color.White, radius = bw / 2f, center = Offset(e.brush[0] * w, e.brush[1] * h), blendMode = BlendMode.DstIn)
    } else if (n == 0) {
        val cs = e.corners()
        val path = androidx.compose.ui.graphics.Path()
        path.moveTo(cs[0] * w, cs[1] * h)
        path.lineTo(cs[2] * w, cs[3] * h)
        path.lineTo(cs[4] * w, cs[5] * h)
        path.lineTo(cs[6] * w, cs[7] * h)
        path.close()
        drawPath(path, Color.White, blendMode = BlendMode.DstIn)
    } else {
        val path = androidx.compose.ui.graphics.Path()
        path.moveTo(e.brush[0] * w, e.brush[1] * h)
        for (k in 1 until n) path.lineTo(e.brush[k * 2] * w, e.brush[k * 2 + 1] * h)
        drawPath(
            path, Color.White,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = bw, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round),
            blendMode = BlendMode.DstIn
        )
    }
    drawIntoCanvas { it.restore() }
}

/** The bitmap art of the sprites, made once and shared by every preview. */
private val spriteArtImages: Map<SpriteKind, ImageBitmap> by lazy {
    SpriteKind.values().filter { it.ordinal >= SpriteKind.CLOUD.ordinal }.associateWith { com.loloapps.flowedit.SpriteArt.forKind(it).asImageBitmap() }
}

/** Puts a colour filter (3 x 3 matrix and offset, 12 numbers) after the look's colour matrix. Same maths as the video. */
private fun mergeFilter(look: FloatArray?, f: FloatArray?): FloatArray? {
    if (f == null) return look
    val fm = floatArrayOf(
        f[0], f[1], f[2], 0f, f[9] * 255f,
        f[3], f[4], f[5], 0f, f[10] * 255f,
        f[6], f[7], f[8], 0f, f[11] * 255f,
        0f, 0f, 0f, 1f, 0f
    )
    if (look == null) return fm
    val out = FloatArray(20)
    for (r in 0 until 4) {
        for (c in 0 until 5) {
            var sum = 0f
            for (k in 0 until 4) sum += fm[r * 5 + k] * look[k * 5 + c]
            if (c == 4) sum += fm[r * 5 + 4]
            out[r * 5 + c] = sum
        }
    }
    return out
}
