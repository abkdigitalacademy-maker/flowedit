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
    private val projects = Projects(ctx)

    private val _project = MutableStateFlow(Project())
    val project: StateFlow<Project> = _project

    private val _pos = MutableStateFlow(0L)
    val posMs: StateFlow<Long> = _pos

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing

    /** Which project is open. Null means the home page. */
    private val _currentId = MutableStateFlow<String?>(null)
    val currentId: StateFlow<String?> = _currentId

    private val _list = MutableStateFlow<List<ProjectInfo>>(emptyList())
    val projectList: StateFlow<List<ProjectInfo>> = _list

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount
    private val undoStack = ArrayDeque<Edits>()
    private val _redoCount = MutableStateFlow(0)
    val redoCount: StateFlow<Int> = _redoCount
    private val redoStack = ArrayDeque<Edits>()

    val exportState: StateFlow<ExportState> = ExportBus.state

    private var player: MediaPlayer? = null
    @Volatile private var lastSeekAt = 0L
    private var pcmV: PcmPlayer? = null
    private var voiceToken = 0

    private fun voiceStart() { val pp = pcmV; if (pp != null) pp.start() else try { player?.start() } catch (e: Exception) { } }
    private fun voicePause() { val pp = pcmV; if (pp != null) pp.pause() else try { player?.pause() } catch (e: Exception) { } }

    init {
        viewModelScope.launch {
            _list.value = withContext(Dispatchers.IO) { projects.migrateLegacy() }
        }
        viewModelScope.launch { tick() }
    }

    fun dismissMessage() { _message.value = null }
    fun showMessage(m: String) { _message.value = m }

    // ------------------------------------------------------------ loading files

    /** Opens a new project if the user is on the home page (for tools that hand something to the video). */
    private fun ensureProject() { if (_currentId.value == null) createProject() }

    // ------------------------------------------------------------ projects

    fun createProject() {
        val cur = _project.value
        // a new project starts clean: only the export settings and the logo are kept (no music, voice-over or caption style from the last one)
        val fresh = Project(settings = cur.settings, logo = cur.logo)
        val id = projects.newId()
        val name = projects.defaultName()
        Store(ctx, id).save(fresh)
        _list.value = projects.touch(id, fresh, name)
        stopAndRelease()
        _pos.value = 0L
        undoStack.clear()
        _undoCount.value = 0
        redoStack.clear(); _redoCount.value = 0
        _project.value = fresh
        _currentId.value = id
    }

    fun openProject(id: String) {
        val p = Store(ctx, id).load()
        if (p == null) {
            _message.value = "I could not open that project."
            return
        }
        stopAndRelease()
        _pos.value = 0L
        undoStack.clear()
        _undoCount.value = 0
        redoStack.clear(); _redoCount.value = 0
        _project.value = p
        _currentId.value = id
        p.voiceUri?.let { openVoice(Uri.parse(it)) }
        fillAspects()
    }

    /** Old projects do not know the shape of their pictures yet: find out in the background. */
    private fun fillAspects() {
        val p0 = _project.value
        val todo = p0.pictures.filter { it.aspect <= 0f }.map { it.uri to it.video }.distinct()
        if (todo.isEmpty()) return
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { todo.associate { (u, v) -> u to mediaAspect(ctx, Uri.parse(u), v) } }
            change { p -> p.copy(pictures = p.pictures.map { if (it.aspect <= 0f) it.copy(aspect = found[it.uri] ?: 16f / 9f) else it }) }
        }
    }

    fun closeProject() {
        stopAndRelease()
        _currentId.value = null
        _list.value = projects.list()
    }

    fun renameProject(id: String, name: String) { _list.value = projects.rename(id, name) }

    fun duplicateProject(id: String) { _list.value = projects.duplicate(id) }

    fun deleteProject(id: String) {
        if (_currentId.value == id) closeProject()
        _list.value = projects.delete(id)
    }

    fun addPictures(uris: List<Uri>) {
        if (uris.isEmpty()) return
        ensureProject()
        viewModelScope.launch {
            val pics = withContext(Dispatchers.IO) {
                uris.map { keepAccess(ctx, it); makePicture(ctx, it, displayName(ctx, it)) }
            }
            var skipped = 0
            var added = 0
            change { p ->
                // Normal mode keeps the order you picked them in. SRT mode puts new pictures in name order (a0-01, a0-02, ...) AFTER the
                // ones already used, and skips any picture that is already in the project, so you can add the rest later.
                if (p.mode == ProjectMode.NORMAL) {
                    val all = p.pictures + pics
                    p.copy(pictures = all, pictureSource = "${all.size} pictures")
                } else {
                    val have = p.pictures.map { it.uri }.toSet() + p.pictures.map { it.name }.toSet()
                    val fresh = pics.filter { it.uri !in have && it.name !in have }.sortedWith { a, b -> naturalCompare(a.name, b.name) }
                    skipped = pics.size - fresh.size
                    added = fresh.size
                    val all = p.pictures + fresh
                    p.copy(pictures = all, pictureSource = "${all.size} pictures")
                }
            }
            if (_project.value.mode == ProjectMode.SRT && skipped > 0) _message.value = "Added $added new pictures. $skipped were already used and were skipped."
        }
    }

    fun setFolder(tree: Uri?) {
        if (tree == null) return
        ensureProject()
        viewModelScope.launch {
            val pics = withContext(Dispatchers.IO) {
                keepAccess(ctx, tree)
                try { listFolderPictures(ctx, tree) } catch (e: Exception) { emptyList() }
            }
            if (pics.isEmpty()) {
                _message.value = "I found no pictures in that folder."
            } else {
                change { p ->
                    if (p.mode == ProjectMode.NORMAL) p.copy(pictures = p.pictures + pics, pictureSource = "${p.pictures.size + pics.size} pictures")
                    else {
                        val have = p.pictures.map { it.uri }.toSet() + p.pictures.map { it.name }.toSet()
                        val fresh = pics.filter { it.uri !in have && it.name !in have }
                        val all = p.pictures + fresh
                        p.copy(pictures = all, pictureSource = "Folder ${folderName(tree)} (${all.size})")
                    }
                }
            }
        }
    }

    /** Puts another picture or clip in scene [index]; the scene keeps its length and everything on it. */
    fun replacePicture(index: Int, uri: Uri) {
        viewModelScope.launch {
            val pic = withContext(Dispatchers.IO) { keepAccess(ctx, uri); makePicture(ctx, uri, displayName(ctx, uri)) }
            editScenes { p ->
                if (index !in p.pictures.indices) p
                else p.copy(pictures = p.pictures.mapIndexed { i, old -> if (i == index) pic.copy(durationMs = old.durationMs) else old })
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
        ensureProject()
        change { it.copy(srtUri = null, srtName = name, cues = cues) }
        seek(0)
    }

    /** Puts a project from a backup file in place of the current one. */
    fun replaceProject(p: Project) {
        ensureProject()
        stopAndRelease()
        _pos.value = 0L
        undoStack.clear()
        _undoCount.value = 0
        redoStack.clear(); _redoCount.value = 0
        change { p.copy(voiceMs = 0L) }
        p.voiceUri?.let { openVoice(Uri.parse(it)) }
    }

    fun newProject() {
        stopAndRelease()
        _pos.value = 0L
        undoStack.clear()
        _undoCount.value = 0
        redoStack.clear(); _redoCount.value = 0
        change { Project(settings = it.settings, audio = it.audio, captions = it.captions, logo = it.logo) }
    }

    // ------------------------------------------------------------ settings and per-scene choices

    fun setSettings(f: (Settings) -> Settings) = change { it.copy(settings = f(it.settings)) }

    /** Changes the video shape and moves stickers, pictures and texts so they stay on the same spot of the picture. */
    fun setShape(sh: VideoShape) = change { p ->
        val moved = p.copy(settings = p.settings.copy(shape = sh))
        val oldC = p.canvasAspect()
        val newC = moved.canvasAspect()
        if (kotlin.math.abs(oldC - newC) < 0.001f) return@change moved
        val fill = p.settings.fitBackground == FitBackground.FILL
        // where the whole picture sits in the frame: left, top, width, height (0..1 of the frame; may be bigger than the frame when it is cropped)
        fun rect(a0: Float, c: Float): FloatArray {
            val a = if (a0 <= 0f) 16f / 9f else a0
            val covers = if (fill) a < c else a >= c   // the picture is as wide as the frame (fit) or taller than it (crop)
            return if (covers) { val h = c / a; floatArrayOf(0f, (1f - h) / 2f, 1f, h) }
            else { val w = a / c; floatArrayOf((1f - w) / 2f, 0f, w, 1f) }
        }
        val scenes = p.scenes
        val pops = p.scenePops.mapValues { (si, list) ->
            val a = scenes.getOrNull(si)?.picture?.aspect ?: 0f
            val o = rect(a, oldC)
            val n = rect(a, newC)
            list.map { pop ->
                if (pop.anchor >= 0) pop
                else {
                    fun mx(v: Float) = n[0] + (v - o[0]) / o[2] * n[2]
                    fun my(v: Float) = n[1] + (v - o[1]) / o[3] * n[3]
                    pop.copy(x = mx(pop.x), y = my(pop.y), toX = pop.toX?.let { mx(it) }, toY = pop.toY?.let { my(it) })
                }
            }
        }
        // effects limited to a box or a drawn line (the wobble box, for one) follow the picture too
        val effects = p.sceneEffects.mapValues { (si, list) ->
            val a = scenes.getOrNull(si)?.picture?.aspect ?: 0f
            val o = rect(a, oldC)
            val n = rect(a, newC)
            val sx = n[2] / o[2]
            val sy = n[3] / o[3]
            fun mx(v: Float) = (n[0] + (v - o[0]) / o[2] * n[2])
            fun my(v: Float) = (n[1] + (v - o[1]) / o[3] * n[3])
            list.map { e ->
                if (!e.areaLimited) e
                else {
                    val br = ArrayList<Float>(e.brush.size)
                    var k = 0
                    while (k + 1 < e.brush.size) { br.add(mx(e.brush[k]).coerceIn(0f, 1f)); br.add(my(e.brush[k + 1]).coerceIn(0f, 1f)); k += 2 }
                    e.copy(
                        x = mx(e.x).coerceIn(0f, 1f), y = my(e.y).coerceIn(0f, 1f),
                        w = (e.w * sx).coerceIn(0.02f, 1f), h = (e.h * sy).coerceIn(0.02f, 1f),
                        brush = br, brushW = (e.brushW * sy).coerceIn(0.01f, 1f)
                    )
                }
            }
        }
        moved.copy(scenePops = pops, sceneEffects = effects)
    }

    private var lastKey: String? = null
    private var lastAt = 0L

    /**
     * Changes the scene-by-scene edits. The old state is kept so Undo can bring it back.
     * Edits made with the same [key] within a moment (a slider being dragged) count as one undo step.
     */
    private fun editScenes(key: String? = null, f: (Project) -> Project) {
        val before = _project.value
        val after = f(before)
        if (after.edits(true) == before.edits(true)) return
        val now = System.currentTimeMillis()
        val together = key != null && key == lastKey && now - lastAt < 1500
        lastKey = key
        lastAt = now
        redoStack.clear(); _redoCount.value = 0
        if (!together) {
            undoStack.addLast(before.edits(after.pictures != before.pictures))
            while (undoStack.size > 40) undoStack.removeFirst()
            _undoCount.value = undoStack.size
        }
        change { after }
    }

    fun setSceneTransition(index: Int, type: TransitionType?) = editScenes { p ->
        p.copy(sceneTransitions = if (type == null) p.sceneTransitions - index else p.sceneTransitions + (index to type))
    }

    /** Gives every scene (except the first and the very short ones) a random transition. */
    fun shuffleTransitions() = editScenes { p ->
        val choices = TransitionType.values().filter { it != TransitionType.CUT }.let { l -> l.filter { it.name in p.settings.transitionPool }.ifEmpty { l } }
        val map = HashMap<Int, TransitionType>()
        for (sc in p.scenes) {
            if (sc.index > 0 && sc.durationMs >= p.settings.minSceneMs) map[sc.index] = choices.random()
        }
        p.copy(sceneTransitions = map)
    }

    fun clearTransitions() = editScenes { it.copy(sceneTransitions = emptyMap()) }

    fun setAudio(f: (AudioSettings) -> AudioSettings) = change { it.copy(audio = f(it.audio)) }
    fun setCaptions(f: (CaptionSettings) -> CaptionSettings) = change { it.copy(captions = f(it.captions)) }

    /** Changes the look of one caption. While "apply to all" is on, the result is given to every caption. */
    fun editCaption(cue: Int, key: String? = null, f: (CaptionLook) -> CaptionLook) = editScenes(key) { p ->
        val nl = f(p.captionLook(cue))
        if (p.captions.applyAll) p.copy(captions = p.captions.copy(look = nl), captionOwn = emptyMap())
        else p.copy(captionOwn = p.captionOwn + (cue to nl))
    }

    /** Turns "apply to all captions" on (the look of [cue] is given to all) or off. */
    fun setCaptionApplyAll(cue: Int, on: Boolean) = editScenes { p ->
        if (on) p.copy(captions = p.captions.copy(applyAll = true, look = p.captionLook(cue)), captionOwn = emptyMap())
        else p.copy(captions = p.captions.copy(applyAll = false))
    }

    fun setCueText(cue: Int, text: String) = editScenes("cuetext") { p ->
        if (cue !in p.cues.indices) p else p.copy(cues = p.cues.mapIndexed { i, c -> if (i == cue) c.copy(text = text) else c })
    }
    fun setLogo(f: (LogoSettings) -> LogoSettings) = change { it.copy(logo = f(it.logo)) }

    /** Sets the volume of every scene sound (or only those with the name [onlyName]) to [volume]. */
    fun setAllSoundVolumes(volume: Float, onlyName: String? = null) = editScenes { p ->
        p.copy(sceneSounds = p.sceneSounds.mapValues { (_, l) -> l.map { if (onlyName == null || it.sound.name == onlyName) it.copy(volume = volume) else it } })
    }

    fun setSceneSounds(index: Int, list: List<SoundCue>) = editScenes { p ->
        p.copy(sceneSounds = if (list.isEmpty()) p.sceneSounds - index else p.sceneSounds + (index to list))
    }

    /** Auto-edit: places effects and scene sounds from the chatbot's plan and/or keywords. One Undo takes it all back. */
    fun autoEdit(planText: String, usePlan: Boolean, useKeywords: Boolean, volume: Float = 0.35f, maxLen: Float = 3f): AutoEdit.Result {
        var result = AutoEdit.Result(0, 0, 0, emptyList(), 0, 0)
        editScenes { p ->
            val (np, r) = AutoEdit.apply(p, planText, usePlan, useKeywords, volume, maxLen)
            result = r
            np
        }
        return result
    }

    /** Sets the volume of every scene sound in the whole video at once. */
    fun setAllSceneSoundVolume(v: Float) = editScenes("allsound") { p ->
        p.copy(sceneSounds = p.sceneSounds.mapValues { (_, l) -> l.map { it.copy(volume = v) } })
    }

    /** Shortens every scene sound to [len] seconds, never past the end of its own scene. Sounds set to fill the scene stay as they are. */
    fun setAllSceneSoundLength(len: Float) = editScenes("allsoundlen") { p ->
        p.copy(sceneSounds = p.sceneSounds.mapValues { (i, l) ->
            val sceneSec = (p.scenes.getOrNull(i)?.durationMs ?: 0L) / 1000f
            l.map { c ->
                if (c.loop) c
                else {
                    val room = (sceneSec - c.atSec).coerceAtLeast(0.3f)
                    val d = minOf(len, room)
                    c.copy(durSec = d, fadeOut = if (c.fadeOut > 0.05f) minOf(c.fadeOut, d / 2f) else minOf(0.5f, d / 2f))
                }
            }
        })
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

    /** Copies what is ticked in [what] from scene [from] onto every scene in [targets]. Replaces what they had. */
    fun copyToScenes(from: Int, targets: Set<Int>, what: Set<String>) = editScenes { p ->
        var e = p.sceneEffects; var o = p.scenePops; var snd = p.sceneSounds
        var tr = p.sceneTransitions; var lk = p.sceneLooks; var mk = p.sceneMasks
        for (i in targets.sorted()) {
            if (i == from || i !in p.scenes.indices) continue
            if ("effects" in what) { val src = p.sceneEffects[from] ?: emptyList(); e = if (src.isEmpty()) e - i else e + (i to src.map { it.copy(id = System.nanoTime() + it.id) }) }
            if ("pops" in what) { val src = p.scenePops[from] ?: emptyList(); o = if (src.isEmpty()) o - i else o + (i to src.map { it.copy(id = System.nanoTime() + it.id) }) }
            if ("sounds" in what) { val src = p.sceneSounds[from] ?: emptyList(); snd = if (src.isEmpty()) snd - i else snd + (i to src.map { it.copy(id = System.nanoTime() + it.id) }) }
            if ("transition" in what) { val src = p.sceneTransitions[from]; tr = if (src == null) tr - i else tr + (i to src) }
            if ("look" in what) { val src = p.sceneLooks[from]; lk = if (src == null) lk - i else lk + (i to src) }
            if ("mask" in what) { val src = p.sceneMasks[from]; mk = if (src == null) mk - i else mk + (i to src) }
        }
        p.copy(sceneEffects = e, scenePops = o, sceneSounds = snd, sceneTransitions = tr, sceneLooks = lk, sceneMasks = mk)
    }

    /** Changes one pop in place, using the newest project (safe to call many times while dragging). */
    fun updatePop(scene: Int, id: Long, key: String? = null, f: (Pop) -> Pop) = editScenes(key) { p ->
        val list = p.scenePops[scene] ?: return@editScenes p
        p.copy(scenePops = p.scenePops + (scene to list.map { if (it.id == id) f(it) else it }))
    }

    fun updateEffect(scene: Int, id: Long, key: String? = null, f: (Effect) -> Effect) = editScenes(key) { p ->
        val list = p.sceneEffects[scene] ?: return@editScenes p
        p.copy(sceneEffects = p.sceneEffects + (scene to list.map { if (it.id == id) f(it) else it }))
    }

    /** The notes page is not part of Undo: it is just saved. */
    fun setNoteText(text: String) { if (_project.value.noteText != text) change { it.copy(noteText = text) } }
    fun setNoteItems(items: List<CheckItem>) { change { it.copy(noteItems = items) } }

    fun setLook(index: Int, look: SceneLook) = editScenes("look$index") { p ->
        p.copy(sceneLooks = if (look.isDefault) p.sceneLooks - index else p.sceneLooks + (index to look))
    }

    /** Gives every scene the same Adjust settings as scene [from]. */
    fun applyLookToAll(from: Int) = editScenes { p ->
        val look = p.sceneLooks[from] ?: SceneLook()
        p.copy(sceneLooks = if (look.isDefault) emptyMap() else p.scenes.associate { it.index to look })
    }

    fun setMask(index: Int, mask: MaskSpec?) = editScenes("mask$index") { p ->
        p.copy(sceneMasks = if (mask == null) p.sceneMasks - index else p.sceneMasks + (index to mask))
    }

    // ------------------------------------------------------------ Normal mode

    fun setMode(mode: ProjectMode) {
        if (_project.value.mode == mode) return
        pausePlayback()
        undoStack.clear()
        _undoCount.value = 0
        redoStack.clear(); _redoCount.value = 0
        change { it.copy(mode = mode) }
        seek(0)
    }

    private fun pausePlayback() {
        voicePause()
        _playing.value = false
    }

    fun setDuration(index: Int, ms: Long) = editScenes("dur$index") { p ->
        if (index !in p.pictures.indices) p
        else p.copy(pictures = p.pictures.mapIndexed { i, pic -> if (i == index) pic.copy(durationMs = ms.coerceIn(300L, 600_000L)) else pic })
    }

    /** Changes the clip settings of the picture in scene [index] (speed, reverse, start). */
    fun setClip(index: Int, change: (Picture) -> Picture) = editScenes("clip$index") { p ->
        if (index !in p.pictures.indices) p
        else p.copy(pictures = p.pictures.mapIndexed { i, pic -> if (i == index && pic.video) change(pic) else pic })
    }

    fun setAllDurations(ms: Long) = editScenes { p ->
        p.copy(pictures = p.pictures.map { it.copy(durationMs = ms.coerceIn(300L, 600_000L)) })
    }

    /** Shares the voice-over's length equally between all the pictures. */
    fun fitToVoice() = editScenes { p ->
        if (p.pictures.isEmpty() || p.voiceMs <= 0L) p
        else {
            val each = (p.voiceMs / p.pictures.size).coerceAtLeast(500L)
            p.copy(pictures = p.pictures.map { it.copy(durationMs = each) })
        }
    }

    /** Rebuilds the project with the pictures in a new order. [order] lists the old scene numbers (a number may appear twice). */
    private fun reorder(p: Project, order: List<Int>): Project {
        fun <T> pick(map: Map<Int, T>, fresh: (T) -> T): Map<Int, T> {
            val seen = HashSet<Int>()
            val out = HashMap<Int, T>()
            for ((newIndex, old) in order.withIndex()) {
                val first = seen.add(old)
                val v = map[old] ?: continue
                out[newIndex] = if (first) v else fresh(v)
            }
            return out
        }
        val transitions = pick(p.sceneTransitions) { it }
        val looks = pick(p.sceneLooks) { it }
        val masks = pick(p.sceneMasks) { it }
        val effects = pick(p.sceneEffects) { list -> list.map { it.copy(id = System.nanoTime() + it.id) } }
        val pops = pick(p.scenePops) { list -> list.map { it.copy(id = System.nanoTime() + it.id) } }
        val sounds = pick(p.sceneSounds) { list -> list.map { it.copy(id = System.nanoTime() + it.id) } }
        return p.copy(
            pictures = order.map { p.pictures[it] }, pictureSource = "${order.size} pictures", sceneTransitions = transitions, sceneLooks = looks, sceneMasks = masks,
            sceneEffects = effects, scenePops = pops, sceneSounds = sounds
        )
    }

    fun moveScene(index: Int, delta: Int) = editScenes { p ->
        val to = index + delta
        if (p.mode != ProjectMode.NORMAL || index !in p.pictures.indices || to !in p.pictures.indices) p
        else {
            val order = p.pictures.indices.toMutableList()
            order[index] = to
            order[to] = index
            reorder(p, order)
        }
    }

    /** Moves the picture at [from] to position [to] (works in both modes). In SRT mode only the pictures move: effects, pops and sounds stay with their subtitle. */
    fun movePicture(from: Int, to: Int) = editScenes { p ->
        if (from !in p.pictures.indices || to !in p.pictures.indices || from == to) p
        else if (p.mode == ProjectMode.NORMAL) {
            val order = p.pictures.indices.toMutableList()
            val x = order.removeAt(from)
            order.add(to, x)
            reorder(p, order)
        } else {
            val list = p.pictures.toMutableList()
            val x = list.removeAt(from)
            list.add(to, x)
            p.copy(pictures = list)
        }
    }

    /** Puts the pictures in file-name order (a0-01, a0-02 ... a1-01 ...). Pictures with other names keep their order and go last. */
    fun sortPicturesByName() = editScenes { p ->
        val idx = p.pictures.indices.sortedWith(compareBy({ pictureOrderKey(p.pictures[it].name) ?: Int.MAX_VALUE }, { it }))
        if (idx == p.pictures.indices.toList()) p
        else if (p.mode == ProjectMode.NORMAL) reorder(p, idx)
        else p.copy(pictures = idx.map { p.pictures[it] })
    }

    /** Removes the picture at [index] (for example a blank panel). In SRT mode the later pictures move up one subtitle; effects, pops and sounds stay with their subtitle. */
    fun deletePicture(index: Int) = editScenes { p ->
        if (index !in p.pictures.indices) p
        else if (p.mode == ProjectMode.NORMAL) reorder(p, p.pictures.indices.filter { it != index })
        else p.copy(pictures = p.pictures.filterIndexed { i, _ -> i != index }, pictureSource = "${p.pictures.size - 1} pictures")
    }

    fun duplicateScene(index: Int) = editScenes { p ->
        if (p.mode != ProjectMode.NORMAL || index !in p.pictures.indices) p
        else {
            val order = ArrayList<Int>()
            for (i in p.pictures.indices) { order.add(i); if (i == index) order.add(i) }
            reorder(p, order)
        }
    }

    /** Cuts scene [index] into two pictures at the play position (or in the middle if the play position is elsewhere). */
    fun splitScene(index: Int) {
        val pos = _pos.value
        editScenes { p ->
            val pic = p.pictures.getOrNull(index)
            if (p.mode != ProjectMode.NORMAL || pic == null || pic.durationMs < 800L) p
            else {
                val sc = p.scenes[index]
                var first = pos - sc.startMs
                if (first < 400L || first > pic.durationMs - 400L) first = pic.durationMs / 2
                val order = ArrayList<Int>()
                for (i in p.pictures.indices) { order.add(i); if (i == index) order.add(i) }
                val r = reorder(p, order)
                r.copy(pictures = r.pictures.mapIndexed { i, x ->
                    when (i) { index -> x.copy(durationMs = first); index + 1 -> x.copy(durationMs = pic.durationMs - first); else -> x }
                })
            }
        }
    }

    fun deleteScene(index: Int) = editScenes { p ->
        if (p.mode != ProjectMode.NORMAL || index !in p.pictures.indices) p
        else reorder(p, p.pictures.indices.filter { it != index })
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        _undoCount.value = undoStack.size
        redoStack.addLast(_project.value.edits(previous.pictures != null))
        while (redoStack.size > 40) redoStack.removeFirst()
        _redoCount.value = redoStack.size
        change { it.withEdits(previous) }
    }

    /** Brings back what the last Undo took away. */
    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        _redoCount.value = redoStack.size
        undoStack.addLast(_project.value.edits(next.pictures != null))
        while (undoStack.size > 40) undoStack.removeFirst()
        _undoCount.value = undoStack.size
        change { it.withEdits(next) }
    }

    // ------------------------------------------------------------ export

    /** [split] true = cut into parts if the setting says so (the whole video); false = one video (test render). If a video is already being made, this one waits in the queue. */
    fun startExport(first: Int, last: Int, split: Boolean = false) {
        val p = _project.value
        if (p.scenes.isEmpty()) return
        val a = first.coerceIn(0, p.scenes.lastIndex)
        val b = last.coerceIn(a, p.scenes.lastIndex)
        val ranges = if (split && p.settings.partSec > 0) p.partRanges(p.settings.partSec).map { r -> r.first.coerceAtLeast(a)..r.last.coerceAtMost(b) }.filter { !it.isEmpty() } else listOf(a..b)
        val job = ranges.mapIndexed { k, r -> p.requestFor(r.first, r.last, k + 1, ranges.size) }
        val startNow = synchronized(ExportBus) {
            ExportBus.queue.add(job)
            val fresh = !ExportBus.active
            if (fresh) ExportBus.active = true
            fresh
        }
        if (startNow) {
            ExportBus.state.value = ExportState.Running(0f, "Starting")
            ContextCompat.startForegroundService(ctx, Intent(ctx, ExportService::class.java))
        } else {
            _message.value = "Added to the queue. It starts when the video before it is done."
        }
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
            voicePause()
            _playing.value = false
            return
        }
        if (_pos.value >= total - 50) seek(0)
        if (_pos.value < _project.value.voiceMs) voiceStart()
        _playing.value = true
    }

    fun seek(ms: Long) {
        val total = _project.value.totalMs
        val target = ms.coerceIn(0L, maxOf(total, 0L))
        try {
            val pp = pcmV
            val mp = player
            val at = minOf(target, _project.value.voiceMs)
            if (pp != null) pp.seekTo(at)
            // SEEK_CLOSEST lands on the exact time; the default only lands on the nearest rough point, which left the voice out of step with the scenes
            else if (mp != null) mp.seekTo(at, MediaPlayer.SEEK_CLOSEST)
            lastSeekAt = android.os.SystemClock.uptimeMillis()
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
        val id = _currentId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            Store(ctx, id).save(snapshot)
            _list.value = projects.touch(id, snapshot)
        }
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
                // In Normal mode the pictures go on after the voice-over ends.
                if (_project.value.mode == ProjectMode.SRT) {
                    _playing.value = false
                    _pos.value = _project.value.totalMs
                }
            }
            player = mp
            val length = try { mp.duration.toLong() } catch (e: Exception) { 0L }
            change { it.copy(voiceMs = length) }
            // The phone's player can read an MP3's time a little stretched (about 2 s over 11 minutes), which drifted the scenes away from the voice.
            // So the sound is decoded once (kept for next time) and played from the exact samples; the wave and the export use the same count.
            val token = ++voiceToken
            val w = withContext(Dispatchers.IO) {
                try { WaveAnalysis.analyze(ctx, uri, ctx.cacheDir, { }, { token != voiceToken }) } catch (e: Throwable) { null }
            }
            if (token != voiceToken || w == null) return@launch
            val pf = WaveAnalysis.pcmFor(ctx.cacheDir, uri) ?: return@launch
            val wasPlaying = _playing.value
            val pos = _pos.value
            val pp = PcmPlayer(pf.first, pf.second)
            try { player?.release() } catch (e: Exception) { }
            player = null
            pcmV = pp
            liveWave = w
            liveWaveFor = uri.toString()
            val real = pp.durationMs
            if (kotlin.math.abs(real - _project.value.voiceMs) > 20L) change { it.copy(voiceMs = real) }
            pp.setBoost(_project.value.audio.voiceBoost)
            pp.seekTo(minOf(pos, real))
            if (wasPlaying && pos < real) pp.start()
        }
    }

    private val live = com.loloapps.flowedit.render.LiveAudio(ctx)
    private var liveWave: Wave? = null
    private var liveWaveFor: String? = null

    private fun stopAndRelease() {
        _playing.value = false
        voiceToken++
        try { player?.release() } catch (e: Exception) { }
        player = null
        pcmV?.release()
        pcmV = null
    }

    /** Moves the playhead while playing. With no voice-over it runs on the clock. */
    private suspend fun tick() {
        var last = System.nanoTime()
        while (true) {
            delay(40)
            val now = System.nanoTime()
            val dt = (now - last) / 1_000_000
            last = now
            if (!_playing.value) {
                live.tick(_project.value, _pos.value, false, null, player)
                continue
            }
            val mp = player
            val proj = _project.value
            if (proj.voiceUri != liveWaveFor) {
                liveWaveFor = proj.voiceUri
                liveWave = null
                val u = proj.voiceUri
                if (u != null) viewModelScope.launch(Dispatchers.IO) {
                    val w = try { WaveAnalysis.analyze(ctx, Uri.parse(u), ctx.cacheDir, { }, { false }) } catch (e: Throwable) { null }
                    if (liveWaveFor == u) liveWave = w
                }
            }
            val pp = pcmV
            if (pp != null) pp.setBoost(proj.audio.voiceBoost)
            val voiceLive = (mp != null || pp != null) && (proj.mode == ProjectMode.SRT || _pos.value < proj.voiceMs - 60)
            if (pp != null && voiceLive) {
                if (!pp.isPlaying) pp.start()
                _pos.value = pp.positionMs()
                // the end of the voice-over (the same end the wave and the export use)
                if (_pos.value >= pp.durationMs - 30L) {
                    pp.pause()
                    pp.seekTo(pp.durationMs)
                    if (proj.mode == ProjectMode.SRT) {
                        _playing.value = false
                        _pos.value = _project.value.totalMs
                    }
                }
            } else if (mp != null && voiceLive) {
                try {
                    if (proj.mode == ProjectMode.NORMAL && !mp.isPlaying) mp.start()
                    // right after a jump the player still reports the old time for a moment: keep the new playhead until it has landed
                    if (android.os.SystemClock.uptimeMillis() - lastSeekAt > 350L) _pos.value = mp.currentPosition.toLong()
                } catch (e: Exception) { }
            } else {
                if (pp != null && pp.isPlaying) pp.pause()
                val total = _project.value.totalMs
                val next = _pos.value + dt
                if (next >= total) {
                    _pos.value = total
                    _playing.value = false
                } else _pos.value = next
            }
            try { live.tick(_project.value, _pos.value, _playing.value, liveWave, player) } catch (e: Throwable) { }
        }
    }

    override fun onCleared() {
        live.release()
        stopAndRelease()
        super.onCleared()
    }
}
