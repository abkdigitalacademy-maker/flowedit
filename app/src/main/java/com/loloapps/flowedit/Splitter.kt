package com.loloapps.flowedit

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Cuts picture sheets (for example 3 x 3 scenes on one big image) into single pictures. */
class SplitterViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext

    /** [number] is the sheet number read from the corner (or typed by the user). [suggested] is a guess for a sheet with no number. */
    class Sheet(val uri: String, val name: String, val number: Int? = null, val suggested: Int? = null)

    private val _byNumber = MutableStateFlow(true)
    /** Sort and name the sheets by the small number in the bottom-right corner. */
    val byNumber: StateFlow<Boolean> = _byNumber
    private val _reading = MutableStateFlow<String?>(null)
    val reading: StateFlow<String?> = _reading

    private val _sheets = MutableStateFlow<List<Sheet>>(emptyList())
    val sheets: StateFlow<List<Sheet>> = _sheets
    private val _rows = MutableStateFlow(3)
    val rows: StateFlow<Int> = _rows
    private val _cols = MutableStateFlow(3)
    val cols: StateFlow<Int> = _cols
    private val _trim = MutableStateFlow(0)
    /** Pixels cut off the inside edge of every piece, to lose thin borders between scenes. */
    val trim: StateFlow<Int> = _trim
    private val _png = MutableStateFlow(true)
    val png: StateFlow<Boolean> = _png
    private val _skipBlank = MutableStateFlow(true)
    /** Do not save panels that are just a flat empty colour (the blank cells of a short last sheet). */
    val skipBlank: StateFlow<Boolean> = _skipBlank
    private val _folder = MutableStateFlow("FlowEdit Split")
    val folder: StateFlow<String> = _folder
    private val _progress = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = _progress
    private val _result = MutableStateFlow<String?>(null)
    val result: StateFlow<String?> = _result
    private val _made = MutableStateFlow<List<Uri>>(emptyList())
    /** The single pictures made by the last run. */
    val made: StateFlow<List<Uri>> = _made
    @Volatile private var cancel = false

    fun setRows(v: Int) { _rows.value = v.coerceIn(1, 12) }
    fun setCols(v: Int) { _cols.value = v.coerceIn(1, 12) }
    fun setTrim(v: Int) { _trim.value = v.coerceIn(0, 200) }
    fun setPng(v: Boolean) { _png.value = v }
    fun setSkipBlank(v: Boolean) { _skipBlank.value = v }
    fun setFolder(v: String) { _folder.value = v.take(60) }
    fun dismissResult() { _result.value = null }
    fun cancelRun() { cancel = true }

    fun setSheets(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                uris.map { keepAccess(ctx, it); Sheet(it.toString(), displayName(ctx, it)) }
                    .sortedWith { a, b -> naturalCompare(a.name, b.name) }
            }
            _made.value = emptyList()
            _sheets.value = list
            if (_byNumber.value) readNumbers(list)
        }
    }

    fun setByNumber(v: Boolean) {
        _byNumber.value = v
        val list = _sheets.value
        if (list.isEmpty()) return
        if (v) viewModelScope.launch { readNumbers(list) }
        else _sheets.value = list.map { Sheet(it.uri, it.name) }.sortedWith { a, b -> naturalCompare(a.name, b.name) }
    }

    /** The user types or corrects a sheet's number. */
    fun setNumber(uri: String, n: Int?) {
        _sheets.value = arrange(_sheets.value.map { if (it.uri == uri) Sheet(it.uri, it.name, n?.coerceIn(1, 260)) else Sheet(it.uri, it.name, it.number) })
    }

    private suspend fun readNumbers(list: List<Sheet>) {
        val read = ArrayList<Sheet>()
        withContext(Dispatchers.IO) {
            val recognizer = try { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) } catch (e: Throwable) { null }
            try {
                for ((i, sheet) in list.withIndex()) {
                    _reading.value = "Reading the numbers: sheet ${i + 1} of ${list.size}"
                    val n = if (recognizer == null) null else try { readNumber(recognizer, Uri.parse(sheet.uri)) } catch (e: Throwable) { null }
                    read.add(Sheet(sheet.uri, sheet.name, n))
                }
            } finally {
                try { recognizer?.close() } catch (e: Throwable) { }
            }
        }
        _reading.value = null
        if (_byNumber.value) _sheets.value = arrange(read)
    }

    /** Looks at the bottom-right corner of the sheet and reads the small number there. Several tries: normal, white digits only, bigger area. */
    private fun readNumber(rec: com.google.mlkit.vision.text.TextRecognizer, uri: Uri): Int? {
        val decoder = ctx.contentResolver.openInputStream(uri)?.use { BitmapRegionDecoder.newInstance(it, false) } ?: return null
        try {
            val w = decoder.width
            val h = decoder.height
            val tries = listOf(Triple(0.80f, 0.82f, false), Triple(0.80f, 0.82f, true), Triple(0.66f, 0.70f, true), Triple(0.66f, 0.70f, false))
            for ((fx, fy, whiteOnly) in tries) {
                val rect = Rect((w * fx).toInt(), (h * fy).toInt(), w, h)
                var bmp = decoder.decodeRegion(rect, BitmapFactory.Options()) ?: continue
                if (bmp.width < 360) {
                    val k = 360f / bmp.width
                    val big = Bitmap.createScaledBitmap(bmp, 360, (bmp.height * k).toInt().coerceAtLeast(1), true)
                    if (big !== bmp) bmp.recycle()
                    bmp = big
                }
                if (whiteOnly) {
                    // keep only the bright digits: black on white reads best
                    val px = IntArray(bmp.width * bmp.height)
                    bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                    for (i in px.indices) {
                        val c = px[i]
                        val bright = minOf(Color.red(c), Color.green(c), Color.blue(c))
                        px[i] = if (bright > 190) Color.BLACK else Color.WHITE
                    }
                    val bw = Bitmap.createBitmap(px, bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                    bmp.recycle()
                    bmp = bw
                }
                val text = try { Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0))).text } catch (e: Throwable) { "" }
                bmp.recycle()
                val n = Regex("\\d{1,3}").findAll(text).map { it.value.toInt() }.firstOrNull { it in 1..260 }
                if (n != null) return n
            }
            return null
        } finally {
            decoder.recycle()
        }
    }

    /** Puts the sheets in number order (sheets with no number last) and suggests numbers for the gaps. */
    private fun arrange(list: List<Sheet>): List<Sheet> {
        val known = list.filter { it.number != null }.sortedWith(compareBy<Sheet> { it.number }.thenComparator { a, b -> naturalCompare(a.name, b.name) })
        val unknown = list.filter { it.number == null }.sortedWith { a, b -> naturalCompare(a.name, b.name) }
        val have = known.mapNotNull { it.number }.toSet()
        val top = have.maxOrNull() ?: 0
        val gaps = (1..top).filter { it !in have }.toMutableList()
        var next = top + 1
        val guessed = if (known.isEmpty()) unknown else unknown.map { s ->
            val g = if (gaps.isNotEmpty()) gaps.removeAt(0) else next++
            Sheet(s.uri, s.name, null, g.coerceAtMost(260))
        }
        return known + guessed
    }

    /** The name a sheet's pieces are saved under: from its number (1 = a0, 2 = a1 ... 10 = a9, 11 = b0), else its own file name. */
    fun sheetBase(sheet: Sheet): String {
        val n = sheet.number
        return if (_byNumber.value && n != null) numberName(n) else sheet.name.substringBeforeLast('.')
    }

    fun clearSheets() { _sheets.value = emptyList() }

    fun run() {
        val list = _sheets.value
        if (list.isEmpty() || _progress.value != null) return
        cancel = false
        val rows = _rows.value
        val cols = _cols.value
        val trim = _trim.value
        val png = _png.value
        val skip = _skipBlank.value
        skippedBlank.set(0)
        val folder = _folder.value.trim().replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "FlowEdit Split" }
        viewModelScope.launch {
            val out = ArrayList<Uri>()
            var failed = 0
            val outcome = withContext(Dispatchers.IO) {
                try {
                    for ((n, sheet) in list.withIndex()) {
                        if (cancel) break
                        _progress.value = "Sheet ${n + 1} of ${list.size}: ${sheet.name}"
                        val made = splitOne(sheet, rows, cols, trim, png, folder, skip)
                        if (made == null) failed++ else out.addAll(made)
                    }
                    null
                } catch (e: Throwable) {
                    e.message ?: e.toString()
                }
            }
            _progress.value = null
            _made.value = out
            _result.value = when {
                outcome != null -> "Stopped: $outcome"
                cancel -> "Stopped. ${out.size} pictures were made."
                else -> "Done: ${out.size} pictures from ${list.size - failed} sheets, saved in Pictures/$folder." +
                    (if (failed > 0) " $failed sheets could not be opened." else "") +
                    (if (skippedBlank.get() > 0) " ${skippedBlank.get()} blank panels were skipped." else "")
            }
        }
    }

    private val skippedBlank = java.util.concurrent.atomic.AtomicInteger(0)

    /** True when the picture is one flat colour (a blank panel). A small number or a few marks do not count. */
    private fun isBlank(b: Bitmap): Boolean {
        val step = 24
        val lum = IntArray(step * step)
        for (y in 0 until step) for (x in 0 until step) {
            val c = b.getPixel((x * (b.width - 1)) / (step - 1), (y * (b.height - 1)) / (step - 1))
            lum[y * step + x] = (Color.red(c) * 3 + Color.green(c) * 6 + Color.blue(c)) / 10
        }
        val sorted = lum.sorted()
        val median = sorted[sorted.size / 2]
        val far = lum.count { Math.abs(it - median) > 14 }
        return far * 100 / lum.size < 3
    }

    private fun splitOne(sheet: Sheet, rows: Int, cols: Int, trim: Int, png: Boolean, folder: String, skip: Boolean): List<Uri>? {
        val uri = Uri.parse(sheet.uri)
        fun open(): BitmapRegionDecoder? = ctx.contentResolver.openInputStream(uri)?.use { BitmapRegionDecoder.newInstance(it, false) }
        val first = open() ?: return null
        val w = first.width
        val h = first.height
        first.recycle()
        val base = sheetBase(sheet).replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "sheet" }
        val digits = maxOf(2, (rows * cols).toString().length)
        val total = rows * cols
        val results = arrayOfNulls<Uri>(total)
        val next = java.util.concurrent.atomic.AtomicInteger(0)
        val workers = minOf(4, maxOf(1, Runtime.getRuntime().availableProcessors() / 2), total)
        val threads = (0 until workers).map {
            Thread {
                val decoder = try { open() } catch (e: Throwable) { null }
                try {
                    if (decoder != null) while (!cancel) {
                        val i = next.getAndIncrement()
                        if (i >= total) break
                        val r = i / cols
                        val c = i % cols
                        val left = c * w / cols + trim
                        val right = (c + 1) * w / cols - trim
                        val top = r * h / rows + trim
                        val bottom = (r + 1) * h / rows - trim
                        if (right - left < 8 || bottom - top < 8) continue
                        val bmp = try { decoder.decodeRegion(Rect(left, top, right, bottom), BitmapFactory.Options()) } catch (e: Throwable) { null } ?: continue
                        if (skip && isBlank(bmp)) { skippedBlank.incrementAndGet(); bmp.recycle(); continue }
                        val name = base + "-" + (i + 1).toString().padStart(digits, '0') + if (png) ".png" else ".jpg"
                        results[i] = save(bmp, name, png, folder)
                        bmp.recycle()
                    }
                } finally {
                    decoder?.recycle()
                }
            }.also { it.start() }
        }
        threads.forEach { it.join() }
        return results.filterNotNull()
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

/** Sheet number to file name: 1 = a0, 2 = a1 ... 10 = a9, 11 = b0, 12 = b1 ... */
fun numberName(n: Int): String {
    val k = (n - 1).coerceIn(0, 259)
    return ('a' + k / 10).toString() + (k % 10).toString()
}

/** The place of a splitter file name in the story: "a0-09.png" is sheet 1, panel 9 = 109; "b2-03" = sheet 23, panel 3 = 2303. Null for any other name. */
fun pictureOrderKey(name: String): Int? {
    val m = Regex("^([a-z])(\\d)-(\\d{1,2})").find(name.trim().lowercase()) ?: return null
    val sheet = (m.groupValues[1][0] - 'a') * 10 + m.groupValues[2].toInt() + 1
    val panel = m.groupValues[3].toInt()
    return sheet * 100 + panel
}

/** The key that should follow [key] in an unbroken run (panel 9 is followed by panel 1 of the next sheet). */
fun nextPictureKey(key: Int): Int {
    val sheet = key / 100
    val panel = key % 100
    return if (panel >= 9) (sheet + 1) * 100 + 1 else sheet * 100 + panel + 1
}
