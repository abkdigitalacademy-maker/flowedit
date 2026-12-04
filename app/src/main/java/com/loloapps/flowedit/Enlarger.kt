package com.loloapps.flowedit

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/** Makes pictures bigger (smooth enlarge plus sharpening). It is a basic helper, not AI. */
class EnlargerViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext

    class Item(val uri: String, val name: String)

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items
    private val _scale = MutableStateFlow(2f)
    val scale: StateFlow<Float> = _scale
    private val _sharp = MutableStateFlow(0.4f)
    val sharp: StateFlow<Float> = _sharp
    private val _png = MutableStateFlow(true)
    val png: StateFlow<Boolean> = _png
    private val _folder = MutableStateFlow("FlowEdit Enlarged")
    val folder: StateFlow<String> = _folder
    private val _progress = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = _progress
    private val _result = MutableStateFlow<String?>(null)
    val result: StateFlow<String?> = _result
    private val _made = MutableStateFlow<List<Uri>>(emptyList())
    val made: StateFlow<List<Uri>> = _made
    @Volatile private var cancel = false

    fun setScale(v: Float) { _scale.value = v }
    fun setSharp(v: Float) { _sharp.value = v.coerceIn(0f, 1f) }
    fun setPng(v: Boolean) { _png.value = v }
    fun setFolder(v: String) { _folder.value = v.take(60) }
    fun dismissResult() { _result.value = null }
    fun cancelRun() { cancel = true }
    fun clearItems() { _items.value = emptyList() }

    fun setItems(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                uris.map { keepAccess(ctx, it); Item(it.toString(), displayName(ctx, it)) }.sortedWith { a, b -> naturalCompare(a.name, b.name) }
            }
            _items.value = list
            _made.value = emptyList()
        }
    }

    fun run() {
        val list = _items.value
        if (list.isEmpty() || _progress.value != null) return
        cancel = false
        val scale = _scale.value
        val sharp = _sharp.value
        val png = _png.value
        val folder = _folder.value.trim().replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "FlowEdit Enlarged" }
        viewModelScope.launch {
            val out = ArrayList<Uri>()
            var failed = 0
            val problem = withContext(Dispatchers.IO) {
                try {
                    for ((n, item) in list.withIndex()) {
                        if (cancel) break
                        _progress.value = "Picture ${n + 1} of ${list.size}: ${item.name}"
                        val saved = try { enlargeOne(item, scale, sharp, png, folder) } catch (e: OutOfMemoryError) { null } catch (e: Exception) { null }
                        if (saved == null) failed++ else out.add(saved)
                    }
                    null
                } catch (e: Throwable) {
                    e.message ?: e.toString()
                }
            }
            _progress.value = null
            _made.value = out
            _result.value = when {
                problem != null -> "Stopped: $problem"
                cancel -> "Stopped. ${out.size} pictures were made."
                else -> "Done: ${out.size} enlarged pictures saved in Pictures/$folder." +
                    (if (failed > 0) " $failed could not be made (too big for this phone, or not readable)." else "")
            }
        }
    }

    private fun enlargeOne(item: Item, scale: Float, sharp: Float, png: Boolean, folder: String): Uri? {
        val uri = Uri.parse(item.uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        // Very large originals are read smaller first, so the phone does not run out of memory.
        var sample = 1
        while (bounds.outWidth.toLong() * bounds.outHeight / (sample * sample) > 12_000_000L) sample *= 2
        val src = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        try {
            val maxPixels = 24_000_000.0
            var k = scale.toDouble()
            val pixels = src.width.toDouble() * src.height
            if (pixels * k * k > maxPixels) k = sqrt(maxPixels / pixels)
            if (k < 1.05) return null
            val w = (src.width * k).toInt().coerceAtLeast(2)
            val h = (src.height * k).toInt().coerceAtLeast(2)
            var big = Bitmap.createScaledBitmap(src, w, h, true)
            if (big === src) big = src.copy(Bitmap.Config.ARGB_8888, true)
            if (!big.isMutable) { val c = big.copy(Bitmap.Config.ARGB_8888, true); big.recycle(); big = c }
            if (sharp > 0.01f) sharpen(big, sharp * 0.8f)
            val base = item.name.substringBeforeLast('.').replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "picture" }
            val label = if (k == Math.rint(k)) k.toInt().toString() else String.format(java.util.Locale.US, "%.1f", k)
            val name = "$base-x$label" + if (png) ".png" else ".jpg"
            val saved = save(big, name, png, folder)
            big.recycle()
            return saved
        } finally {
            src.recycle()
        }
    }

    /** Sharpens in bands of rows so a large picture does not need a second full copy in memory. */
    private fun sharpen(bmp: Bitmap, amount: Float) {
        val w = bmp.width
        val h = bmp.height
        val band = 128
        val shifts = intArrayOf(16, 8, 0)
        val inp = IntArray(w * (band + 2))
        val out = IntArray(w * band)
        var y0 = 0
        while (y0 < h) {
            val rows = minOf(band, h - y0)
            val from = maxOf(0, y0 - 1)
            val to = minOf(h, y0 + rows + 1)
            bmp.getPixels(inp, 0, w, 0, from, w, to - from)
            val offset = y0 - from
            for (r in 0 until rows) {
                for (x in 0 until w) {
                    val c = inp[(r + offset) * w + x]
                    val up = inp[maxOf(0, r + offset - 1) * w + x]
                    val dn = inp[minOf(to - from - 1, r + offset + 1) * w + x]
                    val lf = inp[(r + offset) * w + maxOf(0, x - 1)]
                    val rt = inp[(r + offset) * w + minOf(w - 1, x + 1)]
                    var res = c and (0xFF shl 24)
                    for (shift in shifts) {
                        val v = (c shr shift) and 0xFF
                        val n = ((up shr shift) and 0xFF) + ((dn shr shift) and 0xFF) + ((lf shr shift) and 0xFF) + ((rt shr shift) and 0xFF)
                        val s = (v + (4 * v - n) * amount).toInt().coerceIn(0, 255)
                        res = res or (s shl shift)
                    }
                    out[r * w + x] = res
                }
            }
            bmp.setPixels(out, 0, w, 0, y0, w, rows)
            y0 += rows
        }
    }

    private fun save(bmp: Bitmap, name: String, png: Boolean, folder: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + folder)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use {
                if (png) bmp.compress(Bitmap.CompressFormat.PNG, 100, it) else bmp.compress(Bitmap.CompressFormat.JPEG, 95, it)
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            uri
        } catch (e: Exception) {
            try { resolver.delete(uri, null, null) } catch (x: Exception) { }
            null
        }
    }
}
