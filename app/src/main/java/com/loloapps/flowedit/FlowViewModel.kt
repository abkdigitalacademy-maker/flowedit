package com.loloapps.flowedit

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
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

    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount
    private val undoStack = ArrayDeque<Edits>()

    val exportState: StateFlow<ExportState> = ExportBus.state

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

    /** Uses subtitles made in the subtitle studio instead of an .srt file. */
    fun useSubtitles(cues: List<Cue>, name: String) {
        if (cues.isEmpty()) return
        change { it.copy(srtUri = null, srtName = name, cues = cues) }
        seek(0)
    }

    fun newProject() {
        stopAndRelease()
        _pos.value = 0L
        undoStack.clear()
        _undoCount.value = 0
        change { Project(settings = it.settings, audio = it.audio, captions = it.captions, logo = it.logo) }
    }

    // ------------------------------------------------------------ settings and per-scene choices

    fun setSettings(f: (Settings) -> Settings) = change { it.copy(settings = f(it.settings)) }

    /** Changes the scene-by-scene edits. The old state is kept so Undo can bring it back. */
    private fun editScenes(f: (Project) -> Project) {
        val before = _project.value
        val after = f(before)
        if (after.edits() == before.edits()) return
        undoStack.addLast(before.edits())
        while (undoStack.size > 40) undoStack.removeFirst()
        _undoCount.value = undoStack.size
        change { after }
    }

    fun setSceneTransition(index: Int, type: TransitionType?) = editScenes { p ->
        p.copy(sceneTransitions = if (type == null) p.sceneTransitions - index else p.sceneTransitions + (index to type))
    }

    /** Gives every scene (except the first and the very short ones) a random transition. */
    fun shuffleTransitions() = editScenes { p ->
        val choices = TransitionType.values().filter { it != TransitionType.CUT }
        val map = HashMap<Int, TransitionType>()
        for (sc in p.scenes) {
            if (sc.index > 0 && sc.durationMs >= p.settings.minSceneMs) map[sc.index] = choices.random()
        }
        p.copy(sceneTransitions = map)
    }

    fun clearTransitions() = editScenes { it.copy(sceneTransitions = emptyMap()) }

    fun setAudio(f: (AudioSettings) -> AudioSettings) = change { it.copy(audio = f(it.audio)) }
    fun setCaptions(f: (CaptionSettings) -> CaptionSettings) = change { it.copy(captions = f(it.captions)) }
    fun setLogo(f: (LogoSettings) -> LogoSettings) = change { it.copy(logo = f(it.logo)) }

    fun setSceneSounds(index: Int, list: List<SoundCue>) = editScenes { p ->
        p.copy(sceneSounds = if (list.isEmpty()) p.sceneSounds - index else p.sceneSounds + (index to list))
    }

    fun setSceneEffects(index: Int, list: List<Effect>) = editScenes { p ->
        p.copy(sceneEffects = if (list.isEmpty()) p.sceneEffects - index else p.sceneEffects + (index to list))
    }

    fun setScenePops(index: Int, list: List<Pop>) = editScenes { p ->
        p.copy(scenePops = if (list.isEmpty()) p.scenePops - index else p.scenePops + (index to list))
    }

    /** Copies one scene's effects and/or pops onto scenes [first]..[last] (0 based). Replaces what they had. */
    fun copyScene(from: Int, first: Int, last: Int, effects: Boolean, pops: Boolean) = editScenes { p ->
        var e = p.sceneEffects
        var o = p.scenePops
        for (i in first..last) {
            if (i == from || i !in p.scenes.indices) continue
            if (effects) e = (p.sceneEffects[from] ?: emptyList()).let { src ->
                if (src.isEmpty()) e - i else e + (i to src.map { it.copy(id = System.nanoTime() + it.id) })
            }
            if (pops) o = (p.scenePops[from] ?: emptyList()).let { src ->
                if (src.isEmpty()) o - i else o + (i to src.map { it.copy(id = System.nanoTime() + it.id) })
            }
        }
        p.copy(sceneEffects = e, scenePops = o)
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        _undoCount.value = undoStack.size
        change { it.withEdits(previous) }
    }

    // ------------------------------------------------------------ export

    fun startExport(first: Int, last: Int) {
        val p = _project.value
        if (p.scenes.isEmpty() || ExportBus.state.value is ExportState.Running) return
        val a = first.coerceIn(0, p.scenes.lastIndex)
        val b = last.coerceIn(a, p.scenes.lastIndex)
        ExportBus.request = p.requestFor(a, b)
        ExportBus.state.value = ExportState.Running(0f, "Starting")
        ContextCompat.startForegroundService(ctx, Intent(ctx, ExportService::class.java))
    }

    fun cancelExport() { ExportBus.cancel = true }

    fun clearExportResult() {
        if (ExportBus.state.value !is ExportState.Running) ExportBus.state.value = ExportState.Idle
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
