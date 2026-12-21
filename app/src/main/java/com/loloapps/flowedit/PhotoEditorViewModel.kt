package com.loloapps.flowedit

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Photo editor: one photo, a list of changes (PhotoState) with undo and redo, a live preview, and saving. */
class PhotoEditorViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext

    private val _source = MutableStateFlow<Bitmap?>(null)
    /** The photo at working size. */
    val source: StateFlow<Bitmap?> = _source
    private val _small = MutableStateFlow<Bitmap?>(null)
    /** A smaller copy for the crop tool and the filter tiles. */
    val small: StateFlow<Bitmap?> = _small
    private val _state = MutableStateFlow(PhotoState())
    val state: StateFlow<PhotoState> = _state
    private val _preview = MutableStateFlow<Bitmap?>(null)
    val preview: StateFlow<Bitmap?> = _preview
    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount
    private val _redoCount = MutableStateFlow(0)
    val redoCount: StateFlow<Int> = _redoCount
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy
    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name

    private val undoStack = ArrayList<PhotoState>()
    private val redoStack = ArrayList<PhotoState>()
    private var lastKey: String? = null
    private var lastAt = 0L

    init {
        viewModelScope.launch {
            combine(_source, _state) { s, st -> Pair(s, st) }.collectLatest { pair ->
                val s = pair.first
                if (s == null) _preview.value = null
                else _preview.value = withContext(Dispatchers.Default) { PhotoRender.render(s, pair.second, 1080) }
            }
        }
    }

    fun dismissMessage() { _message.value = null }

    private fun sync() { _undoCount.value = undoStack.size; _redoCount.value = redoStack.size }

    /** Changes the photo's state. Changes with the same [key] within 1.5 seconds (a slider being dragged) count as one undo step. */
    fun edit(key: String? = null, f: (PhotoState) -> PhotoState) {
        val cur = _state.value
        val next = f(cur)
        if (next == cur) return
        val now = System.currentTimeMillis()
        if (key == null || key != lastKey || now - lastAt > 1500L) {
            undoStack.add(cur)
            if (undoStack.size > 40) undoStack.removeAt(0)
        }
        lastKey = key
        lastAt = now
        redoStack.clear()
        _state.value = next
        sync()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(_state.value)
        _state.value = undoStack.removeAt(undoStack.size - 1)
        lastKey = null
        sync()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(_state.value)
        _state.value = redoStack.removeAt(redoStack.size - 1)
        lastKey = null
        sync()
    }

    private fun load(bmp: Bitmap, name: String, start: PhotoState) {
        val k = 1200f / maxOf(bmp.width, bmp.height)
        _small.value = if (k >= 1f) bmp else Bitmap.createScaledBitmap(bmp, maxOf(1, (bmp.width * k).toInt()), maxOf(1, (bmp.height * k).toInt()), true)
        undoStack.clear()
        redoStack.clear()
        lastKey = null
        _name.value = name
        _state.value = start
        _source.value = bmp
        sync()
    }

    fun openPhoto(uri: Uri?) {
        if (uri == null) return
        _busy.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { try { decode(uri) } catch (e: Throwable) { null } }
            _busy.value = false
            if (result == null) _message.value = "I could not open that picture."
            else load(result, displayName(ctx, uri), PhotoState())
        }
    }

    /** An empty canvas of the chosen shape and colour. */
    fun newBlank(ratio: Float, colour: Int) {
        val bmp = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        load(bmp, "Blank canvas", PhotoState(ratio = ratio, bgColour = colour))
    }

    private fun decode(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 3072 || bounds.outHeight / (sample * 2) >= 3072) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        // phone cameras store the turn in the file: apply it so the photo is the right way up
        val turn = try {
            ctx.contentResolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Throwable) { ExifInterface.ORIENTATION_NORMAL }
        val m = Matrix()
        when (turn) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            else -> return bmp
        }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    /** Saves the finished picture in Pictures / FlowEdit Photos. */
    fun save(png: Boolean) {
        val s = _source.value ?: return
        val st = _state.value
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    val bmp = PhotoRender.render(s, st, 3072)
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val fileName = "FlowEdit_$stamp" + if (png) ".png" else ".jpg"
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FlowEdit Photos")
                    }
                    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("no file")
                    ctx.contentResolver.openOutputStream(uri)?.use {
                        if (png) bmp.compress(Bitmap.CompressFormat.PNG, 100, it) else bmp.compress(Bitmap.CompressFormat.JPEG, 95, it)
                    }
                    "Saved in your Pictures folder, in FlowEdit Photos, as $fileName (${bmp.width} x ${bmp.height})."
                } catch (e: Throwable) {
                    "I could not save the picture: ${e.message}"
                }
            }
            _busy.value = false
            _message.value = msg
        }
    }

    /** Back to the start page (choose another photo). */
    fun close() {
        _source.value = null
        _small.value = null
        undoStack.clear()
        redoStack.clear()
        _state.value = PhotoState()
        sync()
    }
}
