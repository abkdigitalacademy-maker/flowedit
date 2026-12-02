package com.loloapps.flowedit

import android.app.Application
import android.media.MediaPlayer
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FlowViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    private val store = Store(ctx)

    private val _project = MutableStateFlow(Project())
    val project: StateFlow<Project> = _project

    private val _pos = MutableStateFlow(0L)
    val posMs: StateFlow<Long> = _pos

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private var player: MediaPlayer? = null

    init {
        store.load()?.let { _project.value = it }
        _project.value.voiceUri?.let { openVoice(Uri.parse(it)) }
        viewModelScope.launch { tick() }
    }

    fun dismissMessage() { _message.value = null }

    // ------------------------------------------------------------ loading files

    fun addPictures(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val pics = withContext(Dispatchers.IO) {
                uris.map { keepAccess(ctx, it); Picture(it.toString(), displayName(ctx, it)) }
                    .sortedWith { a, b -> naturalCompare(a.name, b.name) }
            }
            change { it.copy(pictures = pics, pictureSource = "${pics.size} pictures") }
        }
    }

    fun setFolder(tree: Uri?) {
        if (tree == null) return
        viewModelScope.launch {
            val pics = withContext(Dispatchers.IO) {
                keepAccess(ctx, tree)
                try { listFolderPictures(ctx, tree) } catch (e: Exception) { emptyList() }
            }
            if (pics.isEmpty()) {
                _message.value = "I found no pictures in that folder."
            } else {
                change { it.copy(pictures = pics, pictureSource = "Folder ${folderName(tree)} (${pics.size})") }
            }
        }
    }

    fun clearPictures() = change { it.copy(pictures = emptyList(), pictureSource = null) }

    fun setVoice(uri: Uri?) {
        if (uri == null) {
            stopAndRelease()
            change { it.copy(voiceUri = null, voiceName = null, voiceMs = 0L) }
            return
        }
        keepAccess(ctx, uri)
        change { it.copy(voiceUri = uri.toString(), voiceName = displayName(ctx, uri), voiceMs = 0L) }
        openVoice(uri)
    }

    fun setSrt(uri: Uri?) {
        if (uri == null) {
            change { it.copy(srtUri = null, srtName = null, cues = emptyList()) }
            return
        }
        keepAccess(ctx, uri)
        viewModelScope.launch {
            val cues = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { SubtitleFile.parse(it.readText()) } ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }
            }
            if (cues.isEmpty()) {
                _message.value = "I could not find any subtitles in that file. Is it an .srt file?"
            } else {
                change { it.copy(srtUri = uri.toString(), srtName = displayName(ctx, uri), cues = cues) }
                seek(0)
            }
        }
    }

    fun newProject() {
        stopAndRelease()
        _pos.value = 0L
        change { Project() }
    }

    // ------------------------------------------------------------ playback

    fun togglePlay() {
        val total = _project.value.totalMs
        if (total <= 0L) return
        if (_playing.value) {
            try { player?.pause() } catch (e: Exception) { }
            _playing.value = false
            return
        }
        if (_pos.value >= total - 50) seek(0)
        try { player?.start() } catch (e: Exception) { }
        _playing.value = true
    }

    fun seek(ms: Long) {
        val total = _project.value.totalMs
        val target = ms.coerceIn(0L, maxOf(total, 0L))
        try {
            val mp = player
            if (mp != null) mp.seekTo(minOf(target, _project.value.voiceMs).toInt())
        } catch (e: Exception) { }
        _pos.value = target
    }

    fun selectScene(index: Int) {
        _project.value.scenes.getOrNull(index)?.let { seek(it.startMs) }
    }

    // ------------------------------------------------------------ internals

    private fun change(f: (Project) -> Project) {
        _project.value = f(_project.value)
        val snapshot = _project.value
        viewModelScope.launch(Dispatchers.IO) { store.save(snapshot) }
    }

    private fun openVoice(uri: Uri) {
        viewModelScope.launch {
            stopAndRelease()
            val mp = withContext(Dispatchers.IO) {
                try {
                    MediaPlayer().apply { setDataSource(ctx, uri); prepare() }
                } catch (e: Exception) {
                    null
                }
            }
            if (mp == null) {
                _message.value = "I could not open the voice-over. Please pick it again."
                return@launch
            }
            mp.setOnCompletionListener {
                _playing.value = false
                _pos.value = _project.value.totalMs
            }
            player = mp
            val length = try { mp.duration.toLong() } catch (e: Exception) { 0L }
            change { it.copy(voiceMs = length) }
        }
    }

    private fun stopAndRelease() {
        _playing.value = false
        try { player?.release() } catch (e: Exception) { }
        player = null
    }

    /** Moves the playhead while playing. With no voice-over it runs on the clock. */
    private suspend fun tick() {
        var last = System.nanoTime()
        while (true) {
            delay(40)
            val now = System.nanoTime()
            val dt = (now - last) / 1_000_000
            last = now
            if (!_playing.value) continue
            val mp = player
            if (mp != null) {
                try { _pos.value = mp.currentPosition.toLong() } catch (e: Exception) { }
            } else {
                val total = _project.value.totalMs
                val next = _pos.value + dt
                if (next >= total) {
                    _pos.value = total
                    _playing.value = false
                } else _pos.value = next
            }
        }
    }

    override fun onCleared() {
        stopAndRelease()
        super.onCleared()
    }
}
