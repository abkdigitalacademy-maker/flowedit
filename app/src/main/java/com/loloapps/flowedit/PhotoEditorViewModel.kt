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
    private val _overlays = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    /** The pictures added on top of the photo, by address. */
    val overlays: StateFlow<Map<String, Bitmap>> = _overlays
    private val _selected = MutableStateFlow(0L)
    /** The text, sticker or picture that is selected (0 = none). */
    val selected: StateFlow<Long> = _selected

    private val undoStack = ArrayList<PhotoState>()
    private val redoStack = ArrayList<PhotoState>()
    private var lastKey: String? = null
    private var lastAt = 0L

    init {
        viewModelScope.launch {
            combine(_source, _state, _overlays) { s, st, ov -> Triple(s, st, ov) }.collectLatest { t ->
                val s = t.first
                // the preview is drawn from the smaller copy of the photo: much faster, and it looks the same on the phone screen
                val work = _small.value ?: s
                if (s == null || work == null) _preview.value = null
                else _preview.value = withContext(Dispatchers.Default) { PhotoRender.render(work, t.second, 900, t.third) }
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
        _overlays.value = emptyMap()
        _selected.value = 0L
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
    fun save(png: Boolean, onSaved: ((Uri) -> Unit)? = null) {
        val s = _source.value ?: return
        val st = _state.value
        if (_busy.value) return
        _busy.value = true
        var saved: Uri? = null
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    val bmp = PhotoRender.render(s, st, 3072, _overlays.value)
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
                    saved = uri
                    "Saved in your Pictures folder, in FlowEdit Photos, as $fileName (${bmp.width} x ${bmp.height})."
                } catch (e: Throwable) {
                    "I could not save the picture: ${e.message}"
                }
            }
            _busy.value = false
            val u = saved
            if (u != null && onSaved != null) onSaved(u) else _message.value = msg
        }
    }

    /** Puts another photo in place of this one. Everything else you did (filters, text, frame...) stays. */
    fun replacePhoto(uri: Uri?) {
        if (uri == null) return
        _busy.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { try { decode(uri) } catch (e: Throwable) { null } }
            _busy.value = false
            if (result == null) { _message.value = "I could not open that picture."; return@launch }
            val k = 1200f / maxOf(result.width, result.height)
            _small.value = if (k >= 1f) result else Bitmap.createScaledBitmap(result, maxOf(1, (result.width * k).toInt()), maxOf(1, (result.height * k).toInt()), true)
            _state.value = _state.value.copy(cropL = 0f, cropT = 0f, cropR = 1f, cropB = 1f)
            _source.value = result
        }
    }

    // ------------------------------------------------------------ text, stickers and extra pictures

    fun select(id: Long) { _selected.value = id }

    private fun addLayer(l: PhotoLayer) {
        edit { it.copy(layers = it.layers + l) }
        _selected.value = l.id
    }

    fun addText() = addLayer(PhotoLayer(id = System.nanoTime(), kind = 0, text = "Your text", size = 1.4f))

    fun addSticker(stickerId: Int) = addLayer(PhotoLayer(id = System.nanoTime(), kind = 1, sticker = stickerId, size = 0.3f))

    fun addPicture(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { try { decodeSmall(uri, 2048) } catch (e: Throwable) { null } }
            if (bmp == null) { _message.value = "I could not open that picture."; return@launch }
            _overlays.value = _overlays.value + (uri.toString() to bmp)
            addLayer(PhotoLayer(id = System.nanoTime(), kind = 2, uri = uri.toString(), size = 0.5f))
        }
    }

    /** A different picture for the selected extra picture. */
    fun replaceLayerPicture(id: Long, uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { try { decodeSmall(uri, 2048) } catch (e: Throwable) { null } }
            if (bmp == null) { _message.value = "I could not open that picture."; return@launch }
            _overlays.value = _overlays.value + (uri.toString() to bmp)
            editLayer(id) { it.copy(uri = uri.toString()) }
        }
    }

    private fun decodeSmall(uri: Uri, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxPx || bounds.outHeight / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    /** Changes one layer. Changes with the same [key] close together count as one undo step. */
    fun editLayer(id: Long, key: String? = null, f: (PhotoLayer) -> PhotoLayer) {
        edit(key?.let { "$it$id" }) { st -> st.copy(layers = st.layers.map { if (it.id == id) f(it) else it }) }
    }

    fun deleteLayer(id: Long) {
        edit { st -> st.copy(layers = st.layers.filter { it.id != id }) }
        if (_selected.value == id) _selected.value = 0L
    }

    fun duplicateLayer(id: Long) {
        val l = _state.value.layers.firstOrNull { it.id == id } ?: return
        addLayer(l.copy(id = System.nanoTime(), x = (l.x + 0.06f).coerceAtMost(0.95f), y = (l.y + 0.06f).coerceAtMost(0.95f)))
    }

    /** Back to the start page (choose another photo). */
    fun close() {
        _source.value = null
        _small.value = null
        _overlays.value = emptyMap()
        _selected.value = 0L
        undoStack.clear()
        redoStack.clear()
        _state.value = PhotoState()
        sync()
    }
}
