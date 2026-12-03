package com.loloapps.flowedit

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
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

/** Cuts picture sheets (for example 3 x 3 scenes on one big image) into single pictures. */
class SplitterViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext

    class Sheet(val uri: String, val name: String)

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
            _sheets.value = list
            _made.value = emptyList()
        }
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
        val folder = _folder.value.trim().replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "FlowEdit Split" }
        viewModelScope.launch {
            val out = ArrayList<Uri>()
            var failed = 0
            val outcome = withContext(Dispatchers.IO) {
                try {
                    for ((n, sheet) in list.withIndex()) {
                        if (cancel) break
                        _progress.value = "Sheet ${n + 1} of ${list.size}: ${sheet.name}"
                        val made = splitOne(sheet, rows, cols, trim, png, folder)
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
                    (if (failed > 0) " $failed sheets could not be opened." else "")
            }
        }
    }

    private fun splitOne(sheet: Sheet, rows: Int, cols: Int, trim: Int, png: Boolean, folder: String): List<Uri>? {
        val uri = Uri.parse(sheet.uri)
        val decoder = ctx.contentResolver.openInputStream(uri)?.use { BitmapRegionDecoder.newInstance(it, false) } ?: return null
        val out = ArrayList<Uri>()
        try {
            val w = decoder.width
            val h = decoder.height
            val base = sheet.name.substringBeforeLast('.').replace(Regex("[\\\\/:*?\"<>|]"), "").ifEmpty { "sheet" }
            val digits = maxOf(2, (rows * cols).toString().length)
            var index = 1
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (cancel) return out
                    val left = c * w / cols + trim
                    val right = (c + 1) * w / cols - trim
                    val top = r * h / rows + trim
                    val bottom = (r + 1) * h / rows - trim
                    if (right - left < 8 || bottom - top < 8) { index++; continue }
                    val bmp = decoder.decodeRegion(Rect(left, top, right, bottom), BitmapFactory.Options()) ?: continue
                    val name = base + "-" + index.toString().padStart(digits, '0') + if (png) ".png" else ".jpg"
                    val saved = save(bmp, name, png, folder)
                    bmp.recycle()
                    if (saved != null) out.add(saved)
                    index++
                }
            }
        } finally {
            decoder.recycle()
        }
        return out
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
