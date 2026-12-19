package com.loloapps.flowedit

import android.app.Application
import android.content.ContentValues
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The subtitle studio: one voice-over, its subtitles, a timeline to fix them on. */
class StudioViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val file = File(ctx.filesDir, "studio.json")

    private val _cues = MutableStateFlow<List<Cue>>(emptyList())
    val cues: StateFlow<List<Cue>> = _cues
    private val _audioUri = MutableStateFlow<String?>(null)
    val audioUri: StateFlow<String?> = _audioUri
    private val _audioName = MutableStateFlow<String?>(null)
    val audioName: StateFlow<String?> = _audioName
    private val _wave = MutableStateFlow<Wave?>(null)
    val wave: StateFlow<Wave?> = _wave
    private val _busy = MutableStateFlow<String?>(null)
    /** What the studio is busy with right now (shown as a bar), or null. */
    val busy: StateFlow<String?> = _busy
    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs
    private val _pos = MutableStateFlow(0L)
    val pos: StateFlow<Long> = _pos
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing
    private val _selected = MutableStateFlow(-1)
    val selected: StateFlow<Int> = _selected
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount

    private val undoStack = ArrayDeque<List<Cue>>()
    private var player: MediaPlayer? = null
    private var pcm: PcmPlayer? = null
    private var stopAt: Long = -1L
    private var playStartedAt = 0L
    private var analysis: Job? = null
    @Volatile private var cancelFlag = false

    init {
        load()
        _audioUri.value?.let { openAudio(Uri.parse(it)) }
        viewModelScope.launch { tick() }
    }

    fun dismissMessage() { _message.value = null }

    private val _locked = MutableStateFlow(false)
    /** While true, the times cannot change (only the text can), so proofreading cannot move a box by accident. */
    val locked: StateFlow<Boolean> = _locked
    fun setLocked(on: Boolean) { _locked.value = on }

    private fun timesLocked(): Boolean {
        if (!_locked.value) return false
        _message.value = "The times are locked. Switch off the lock to change them."
        return true
    }
    private var textEditIndex = -1
    private var textEditAt = 0L

    // ------------------------------------------------------------ files

    fun loadAudio(uri: Uri?) {
        if (uri == null) return
        keepAccess(ctx, uri)
        _audioUri.value = uri.toString()
        _audioName.value = displayName(ctx, uri)
        _wave.value = null
        save()
        openAudio(uri)
    }

    fun loadSrt(uri: Uri?) {
        if (uri == null) return
        keepAccess(ctx, uri)
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { SubtitleFile.parse(it.readText()) } ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }
            }
            if (list.isEmpty()) _message.value = "I could not find any subtitles in that file. Is it an .srt file?"
            else {
                val tidy = SubtitleOps.tidy(list)
                set(tidy, -1)
                _message.value = "Loaded ${tidy.size} subtitles." + if (tidy.size != list.size || tidy != list) " (I fixed overlaps between boxes.)" else ""
            }
        }
    }

    private fun openAudio(uri: Uri) {
        analysis?.cancel()
        cancelFlag = true
        stopPlayer()
        analysis = viewModelScope.launch {
            val mp = withContext(Dispatchers.IO) {
                try { MediaPlayer().apply { setDataSource(ctx, uri); prepare() } } catch (e: Exception) { null }
            }
            if (mp == null) {
                _message.value = "I could not open that audio file. Please choose it again."
                return@launch
            }
            mp.setOnCompletionListener { _playing.value = false }
            player = mp
            _durationMs.value = try { mp.duration.toLong() } catch (e: Exception) { 0L }
            _busy.value = "Listening to the voice-over to draw the sound wave…"
            cancelFlag = false
            val w = withContext(Dispatchers.IO) {
                try {
                    WaveAnalysis.analyze(ctx, uri, ctx.cacheDir, { f -> _busy.value = "Listening to the voice-over to draw the sound wave… ${(f * 100).toInt()}%" }, { cancelFlag })
                } catch (e: Exception) {
                    null
                }
            }
            _busy.value = null
            if (w != null) {
                _wave.value = w
                val pf = WaveAnalysis.pcmFor(ctx.cacheDir, uri)
                if (pf != null) {
                    // from now on the sound is played from the very samples the wave was drawn from, so line and voice agree
                    try { player?.release() } catch (e: Exception) { }
                    player = null
                    _playing.value = false
                    val pp = PcmPlayer(pf.first, pf.second)
                    pcm = pp
                    _durationMs.value = pp.durationMs
                    _pos.value = _pos.value.coerceIn(0L, pp.durationMs)
                    pp.seekTo(_pos.value)
                } else if (_durationMs.value <= 0L) _durationMs.value = w.durationMs
            } else if (!cancelFlag) {
                _message.value = "I could not read the sound of that file, so there is no wave. You can still work with the subtitles."
            }
        }
    }

    // ------------------------------------------------------------ playing

    fun togglePlay() {
        if (player == null && pcm == null) return
        if (_playing.value) {
            pause()
        } else {
            stopAt = -1L
            if (_pos.value >= _durationMs.value - 50) seek(0)
            startSound()
            _playing.value = true
        }
    }

    private fun startSound() {
        val pp = pcm
        if (pp != null) pp.start() else try { player?.start() } catch (e: Exception) { }
    }

    fun pause() {
        val pp = pcm
        if (pp != null) pp.pause() else try { player?.pause() } catch (e: Exception) { }
        _playing.value = false
    }

    fun seek(ms: Long) {
        val t = ms.coerceIn(0L, maxOf(_durationMs.value, 0L))
        val pp = pcm
        if (pp != null) pp.seekTo(t) else try { player?.seekTo(t, android.media.MediaPlayer.SEEK_CLOSEST) } catch (e: Exception) { }
        _pos.value = t
    }

    /** Plays just the chosen subtitle, then stops. */
    fun playSelected() {
        val c = _cues.value.getOrNull(_selected.value) ?: return
        if (player == null && pcm == null) return
        seek(c.startMs)
        stopAt = c.endMs
        playStartedAt = android.os.SystemClock.uptimeMillis()
        startSound()
        _playing.value = true
    }

    fun select(i: Int) { _selected.value = i }

    private suspend fun tick() {
        while (true) {
            delay(40)
            if (!_playing.value) continue
            val pp = pcm
            if (pp != null) {
                _pos.value = pp.positionMs()
                // the end of the voice-over: stop there, never run past it
                if (_pos.value >= pp.durationMs - 30L) {
                    pause()
                    pp.seekTo(pp.durationMs)
                    _pos.value = pp.durationMs
                    stopAt = -1L
                    continue
                }
            } else {
                val mp = player ?: continue
                try { _pos.value = mp.currentPosition.toLong() } catch (e: Exception) { }
            }
            if (stopAt >= 0 && android.os.SystemClock.uptimeMillis() - playStartedAt > 250L && _pos.value >= stopAt) {
                pause()
                stopAt = -1L
            }
        }
    }

    /** Takes the voice-over away (the subtitles stay). */
    fun removeAudio() {
        analysis?.cancel()
        cancelFlag = true
        stopPlayer()
        _audioUri.value = null
        _audioName.value = null
        _wave.value = null
        _durationMs.value = _cues.value.maxOfOrNull { it.endMs } ?: 0L
        _pos.value = 0L
        save()
    }

    private fun stopPlayer() {
        _playing.value = false
        try { player?.release() } catch (e: Exception) { }
        player = null
        pcm?.release()
        pcm = null
    }

    // ------------------------------------------------------------ editing

    private fun set(list: List<Cue>, select: Int) {
        undoStack.addLast(_cues.value)
        while (undoStack.size > 60) undoStack.removeFirst()
        _undoCount.value = undoStack.size
        _cues.value = list
        _selected.value = select.coerceAtMost(list.lastIndex)
        save()
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        _undoCount.value = undoStack.size
        _cues.value = prev
        _selected.value = _selected.value.coerceAtMost(prev.lastIndex)
        save()
    }

    fun clearAll() = set(emptyList(), -1)

    fun splitAtPlayhead() {
        if (timesLocked()) return
        val list = _cues.value
        val i = SubtitleOps.indexAt(list, _pos.value)
        if (i < 0) { _message.value = "Move the orange line onto a subtitle first."; return }
        val out = SubtitleOps.split(list, i, _pos.value)
        if (out == null) _message.value = "The line is too close to the edge of the subtitle. Move it a little further in."
        else set(out, i + 1)
    }

    fun addAtPlayhead() {
        if (timesLocked()) return
        val r = SubtitleOps.addAt(_cues.value, _pos.value, _durationMs.value)
        if (r == null) _message.value = "The orange line is on a subtitle. Move it into a gap to add a new one (or use Split)."
        else set(r.first, r.second)
    }

    /** Typing in the text box while on a gap: makes a new subtitle there with that text. */
    fun addTextAtPlayhead(text: String) {
        if (timesLocked()) return
        val r = SubtitleOps.addAt(_cues.value, _pos.value, _durationMs.value)
        if (r == null) { _message.value = "No room for a subtitle here. Move the orange line a little."; return }
        set(SubtitleOps.setText(r.first, r.second, text), r.second)
    }

    fun deleteSelected() {
        if (timesLocked()) return
        val i = _selected.value
        if (i < 0) return
        set(SubtitleOps.delete(_cues.value, i), minOf(i, _cues.value.size - 2))
    }

    fun joinNext() {
        if (timesLocked()) return
        val i = _selected.value
        if (i < 0 || i >= _cues.value.lastIndex) return
        set(SubtitleOps.joinNext(_cues.value, i), i)
    }

    /** Typing in a subtitle: saved at once, and the keystrokes of one burst count as one undo step. */
    fun setText(i: Int, text: String) {
        val now = android.os.SystemClock.uptimeMillis()
        val out = SubtitleOps.setText(_cues.value, i, text)
        if (i == textEditIndex && now - textEditAt < 1500L) {
            _cues.value = out
            save()
        } else {
            set(out, i)
        }
        textEditIndex = i
        textEditAt = now
    }

    fun closeGaps() {
        if (timesLocked()) return
        val gaps = SubtitleOps.gapCount(_cues.value)
        if (gaps == 0) { _message.value = "There are no gaps between your subtitles."; return }
        set(SubtitleOps.closeGaps(_cues.value), _selected.value)
        _message.value = "Closed $gaps gaps."
    }

    // Dragging the start edge of a subtitle. One undo step for the whole drag.
    fun dragBegin() {
        if (_locked.value) return
        undoStack.addLast(_cues.value)
        while (undoStack.size > 60) undoStack.removeFirst()
        _undoCount.value = undoStack.size
    }

    fun dragStart(i: Int, ms: Long) { if (_locked.value) return; _cues.value = SubtitleOps.moveStart(_cues.value, i, ms) }

    /** Moves one edge (start or end) of a subtitle. The neighbours stay where they are; a gap may open. */
    fun dragEdge(i: Int, isEnd: Boolean, ms: Long) {
        if (_locked.value) return
        // within 0.12 s of the orange line the edge snaps exactly onto it
        val t = if (kotlin.math.abs(ms - _pos.value) <= 120L) _pos.value else ms
        _cues.value = if (isEnd) SubtitleOps.moveEnd(_cues.value, i, t, _durationMs.value) else SubtitleOps.moveStart(_cues.value, i, t)
    }

    fun dragEnd() {
        if (_locked.value) return
        if (undoStack.isNotEmpty() && undoStack.last() == _cues.value) {
            undoStack.removeLast()
            _undoCount.value = undoStack.size
        }
        save()
    }

    // ------------------------------------------------------------ script

    fun makeFromScript(script: String, splitAtCommas: Boolean = true) {
        val w = _wave.value
        if (w == null) { _message.value = "I need the sound wave first. Choose the voice-over and wait until it has been read."; return }
        if (script.isBlank()) return
        viewModelScope.launch {
            val total = maxOf(_durationMs.value, w.durationMs)
            var note = ""
            var exact: List<Cue>? = null
            val uriNow = _audioUri.value?.let { Uri.parse(it) }
            val pf = uriNow?.let { WaveAnalysis.pcmFor(ctx.cacheDir, it) }
            if (pf != null) {
                cancelFlag = false
                if (!SpeechModel.ready(ctx)) {
                    _busy.value = "Downloading the speech model, once only (about 40 MB)… 0%"
                    val err = withContext(Dispatchers.IO) {
                        SpeechModel.download(ctx, { f -> _busy.value = "Downloading the speech model, once only (about 40 MB)… ${(f * 100).toInt()}%" }, { cancelFlag })
                    }
                    if (err != null) note = " (I could not download the speech model: $err. Connect to the internet and try again for exact timing. This time I used the pause method.)"
                }
                if (SpeechModel.ready(ctx)) {
                    _busy.value = "Listening to every word of the voice-over… 0%"
                    exact = withContext(Dispatchers.Default) {
                        try {
                            val spoken = SpeechWords.recognize(ctx, pf.first, pf.second, { f -> _busy.value = "Listening to every word of the voice-over… ${(f * 100).toInt()}%" }, { cancelFlag })
                            if (spoken == null) null else WordAlign.align(script, spoken, total, splitAtCommas)
                        } catch (e: Throwable) { null }
                    }
                    if (exact == null && note.isEmpty()) note = " (The words could not be matched well, so I used the pause method. Check that the script is the same as the voice-over.)"
                }
            }
            val usedExact = exact != null && exact.isNotEmpty()
            val made = if (usedExact) exact!! else {
                _busy.value = "Matching your script to the pauses…"
                withContext(Dispatchers.Default) {
                    try { ScriptAlign.align(script, w.pauses(), total, splitAtCommas) } catch (e: Exception) { emptyList() }
                }
            }
            _busy.value = null
            if (made.isEmpty()) _message.value = "I could not make subtitles from that script."
            else {
                set(SubtitleOps.tidy(made), -1)
                _message.value = (if (usedExact) "Made ${made.size} subtitles from your script, placed on the exact words of the voice-over. Play through them and fix any that are off." else "Made ${made.size} subtitles from your script. Play through them and fix any that are off, using the timeline.") + note
            }
        }
    }

    // ------------------------------------------------------------ saving

    /** Writes the subtitles as an .srt file into Downloads/FlowEdit. */
    fun exportSrt(onDone: (String) -> Unit) {
        val list = _cues.value
        if (list.isEmpty()) return
        val base = (_audioName.value ?: "subtitles").substringBeforeLast('.').ifBlank { "subtitles" }
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, "$base.srt")
                        put(MediaStore.Downloads.MIME_TYPE, "application/x-subrip")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FlowEdit")
                    }
                    val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("no file")
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(SubtitleOps.toSrt(list).toByteArray(Charsets.UTF_8)) }
                    "Saved ${list.size} subtitles in your Downloads folder, in FlowEdit, as $base.srt."
                } catch (e: Exception) {
                    "I could not save the file: ${e.message}"
                }
            }
            onDone(msg)
        }
    }

    private fun save() {
        val list = _cues.value
        val uri = _audioUri.value
        val name = _audioName.value
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val o = JSONObject()
                o.put("audioUri", uri ?: JSONObject.NULL)
                o.put("audioName", name ?: JSONObject.NULL)
                o.put("cues", JSONArray().also { a -> list.forEach { a.put(JSONObject().put("s", it.startMs).put("e", it.endMs).put("t", it.text)) } })
                val tmp = File(ctx.filesDir, "studio.tmp")
                tmp.writeText(o.toString())
                tmp.renameTo(file)
            } catch (e: Exception) {
            }
        }
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val o = JSONObject(file.readText())
            _audioUri.value = if (o.isNull("audioUri")) null else o.getString("audioUri")
            _audioName.value = if (o.isNull("audioName")) null else o.getString("audioName")
            val a = o.getJSONArray("cues")
            _cues.value = (0 until a.length()).map { val c = a.getJSONObject(it); Cue(c.getLong("s"), c.getLong("e"), c.getString("t")) }
        } catch (e: Exception) {
        }
    }

    override fun onCleared() {
        cancelFlag = true
        stopPlayer()
        super.onCleared()
    }
}
