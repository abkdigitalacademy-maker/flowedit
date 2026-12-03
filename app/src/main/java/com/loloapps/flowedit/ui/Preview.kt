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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.loloapps.flowedit.PopKind
import com.loloapps.flowedit.PopMotion
import com.loloapps.flowedit.SpriteKind
import com.loloapps.flowedit.anchorCentre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The pop's picture, made in the background. For text it is sized for a frame [frameW] pixels wide. */
@Composable
private fun rememberPopBitmap(pop: Pop, frameW: Int): ImageBitmap? {
    val ctx = LocalContext.current
    val state = produceState<ImageBitmap?>(null, pop.kind, pop.text, pop.colour, pop.size, pop.imageUri, frameW) {
        value = withContext(Dispatchers.Default) {
            try {
                val made = when (pop.kind) {
                    PopKind.TEXT -> if (frameW > 0) PopBitmap.text(pop, frameW) else null
                    PopKind.ARROW -> PopBitmap.arrow(pop)
                    PopKind.PICTURE -> pop.imageUri?.let { decodePicture(ctx, android.net.Uri.parse(it), 1024) }
                }
                made?.asImageBitmap()
            } catch (e: Throwable) {
                null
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
    onPinch: ((Float) -> Unit)? = null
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
    val bitmaps = pops.map { pop -> key(pop.id) { rememberPopBitmap(pop, frame.width) } }

    Box(
        modifier
            .background(Color.Black)
            .onSizeChanged { sizeState.value = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (size.width > 0 && size.height > 0) dragNow?.invoke(pan.x / size.width, pan.y / size.height)
                    if (zoom != 1f) pinchNow?.invoke(zoom)
                }
            }
    ) {
        PictureView(
            pictureUri,
            Modifier.fillMaxSize().graphicsLayer {
                translationX = shakeX * size.width
                translationY = shakeY * size.height
                scaleX = shakeZoom
                scaleY = shakeZoom
            },
            maxPx = 1280, scale = ContentScale.Fit
        )
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (e in effects) {
                for (sp in Effects.sprites(e, tSec)) {
                    val color = Color(sp.color).copy(alpha = sp.alpha.coerceIn(0f, 1f))
                    val c = Offset(sp.x * w, sp.y * h)
                    when (sp.kind) {
                        SpriteKind.DOT -> drawCircle(color, radius = sp.size * h / 2f, center = c)
                        SpriteKind.STREAK -> rotate(sp.angle, pivot = c) {
                            drawLine(color, Offset(c.x, c.y - sp.length * h / 2f), Offset(c.x, c.y + sp.length * h / 2f), strokeWidth = (sp.size * h).coerceAtLeast(1f))
                        }
                        SpriteKind.FILL -> drawRect(color)
                        SpriteKind.VIGNETTE -> drawRect(
                            Brush.radialGradient(
                                0f to Color.Transparent, 0.5f to Color.Transparent, 1f to color,
                                center = Offset(w / 2f, h / 2f), radius = maxOf(w, h) * 0.72f
                            )
                        )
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
                    dw = pop.size * w * look.scale
                    dh = dw * bmp.height / bmp.width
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
                    rotate(pop.angle, Offset.Zero)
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
