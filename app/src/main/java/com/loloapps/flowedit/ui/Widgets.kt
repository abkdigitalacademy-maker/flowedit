package com.loloapps.flowedit.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** A shiny main button: lit from the top, with a soft highlight and a thin bright edge. */
@Composable
fun GlossButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val base = if (enabled) Palette.Electric else Color(0xFF3A3166)
    val body = Brush.verticalGradient(listOf(lerp(base, Color.White, 0.28f), base, lerp(base, Color.Black, 0.28f)))
    Box(
        modifier
            .clip(shape)
            .background(body)
            .border(1.dp, Color.White.copy(alpha = if (enabled) 0.5f else 0.12f), shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (enabled) 0.30f else 0.06f),
                        0.5f to Color.White.copy(alpha = 0.02f),
                        1f to Color.Transparent
                    )
                )
        )
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides (if (enabled) Color.White else Palette.Muted)) {
                ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
            }
        }
    }
}

/** A round shiny button, used for play and pause. */
@Composable
fun GlossCircle(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val body = Brush.verticalGradient(
        listOf(lerp(Palette.Electric, Color.White, 0.3f), Palette.Electric, lerp(Palette.Electric, Color.Black, 0.3f))
    )
    Box(
        modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(body)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0f to Color.White.copy(alpha = 0.3f), 0.5f to Color.Transparent)
            )
        )
        CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
    }
}

/** A glossy card that groups related things. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(Palette.Card, if (Themes.isDark) Color.White else Palette.Electric, if (Themes.isDark) 0.09f else 0.12f), Palette.Card)))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Palette.Electric.copy(alpha = 0.2f))),
                shape
            )
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** A thin slider: tap or drag anywhere on it. [fraction] is 0..1. */
@Composable
fun ThinSlider(fraction: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    var width by remember { mutableFloatStateOf(1f) }
    val latest by rememberUpdatedState(onChange)
    val f = fraction.coerceIn(0f, 1f)
    val thumb = 18.dp
    Box(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { o -> latest((o.x / width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    latest((change.position.x / width).coerceIn(0f, 1f))
                }
            }
    ) {
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp)
                .clip(RoundedCornerShape(2.dp)).background(Color(0x55888888))
        )
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth(f).height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.horizontalGradient(listOf(Palette.Electric, Palette.Cyan)))
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((f * width - thumb.toPx() / 2f).roundToInt(), 0) }
                .size(thumb)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, lerp(Palette.Electric, Color.White, 0.35f))))
                .border(2.dp, Palette.Electric, CircleShape)
        )
    }
}

private object PictureCache {
    val cache = LruCache<String, Bitmap>(60)
}

internal fun decodePicture(ctx: Context, uri: Uri, maxPx: Int): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxPx || bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: com.loloapps.flowedit.VideoFrames.thumb(ctx, uri, maxPx)
    } catch (e: Throwable) {
        null
    }
}

/** Shows a picture from its address, loaded in the background and kept in a small cache. */
@Composable
fun PictureView(uri: String?, modifier: Modifier = Modifier, maxPx: Int = 400, scale: ContentScale = ContentScale.Crop) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, uri, maxPx) {
        value = if (uri == null) null else {
            val key = "$uri@$maxPx"
            PictureCache.cache.get(key) ?: withContext(Dispatchers.IO) { decodePicture(ctx, Uri.parse(uri), maxPx) }
                ?.also { PictureCache.cache.put(key, it) }
        }
    }
    Box(modifier.background(Color(0xFF0E0A20))) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = scale) }
    }
}

/** One icon+label tool in the tool row under the preview. */
@Composable
fun ToolChip(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected)
        Brush.verticalGradient(listOf(lerp(Palette.Electric, Color.White, 0.3f), Palette.Electric, lerp(Palette.Electric, Color.Black, 0.25f)))
    else {
        val tints = listOf(0xFF2E9E8F, 0xFF8E5CFF, 0xFFE08A1E, 0xFF3A7BD5, 0xFFD9487A, 0xFF3AA55D, 0xFF5A6BD8, 0xFFC9A227)
        val tint = Color(tints[(label.hashCode() and 0x7fffffff) % tints.size].toInt())
        Brush.verticalGradient(listOf(lerp(Palette.Card, tint, 0.55f), lerp(Palette.Card, tint, 0.3f)))
    }
    Column(
        Modifier.widthIn(min = 68.dp).clip(shape).background(bg)
            .border(1.dp, Color.White.copy(alpha = if (selected) 0.5f else 0.12f), shape)
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(icon, fontSize = 19.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
    }
}

/** A label with its value on the right, and a thin slider under it. */
@Composable
fun LabeledSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row {
            Text(label, Modifier.weight(1f))
            Text(valueText, color = Palette.Cyan)
        }
        ThinSlider(
            fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f),
            onChange = { onChange(range.start + it * (range.endInclusive - range.start)) }
        )
    }
}
