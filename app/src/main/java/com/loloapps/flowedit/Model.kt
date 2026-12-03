package com.loloapps.flowedit

/** One picture the user chose. [uri] is a content:// address kept as text so it can be saved. */
data class Picture(val uri: String, val name: String)

/** One timed line from the subtitle file. */
data class Cue(val startMs: Long, val endMs: Long, val text: String)

/** One scene of the video: a picture shown for a stretch of the voice-over. */
data class Scene(val index: Int, val picture: Picture?, val startMs: Long, val endMs: Long, val text: String) {
    val durationMs: Long get() = endMs - startMs
}

/** Everything the user has loaded. Scenes are worked out from it, never stored. */
data class Project(
    val pictures: List<Picture> = emptyList(),
    val pictureSource: String? = null,
    val voiceUri: String? = null,
    val voiceName: String? = null,
    val srtUri: String? = null,
    val srtName: String? = null,
    val cues: List<Cue> = emptyList(),
    val voiceMs: Long = 0L,
    val settings: Settings = Settings(),
    /** Transitions the user chose by hand for one scene (key = scene number, 0 based). */
    val sceneTransitions: Map<Int, TransitionType> = emptyMap(),
    /** Overlay effects on each scene (key = scene number, 0 based). */
    val sceneEffects: Map<Int, List<Effect>> = emptyMap(),
    /** Pop text, pictures and arrows on each scene. */
    val scenePops: Map<Int, List<Pop>> = emptyMap(),
    /** Sounds placed on single scenes. */
    val sceneSounds: Map<Int, List<SoundCue>> = emptyMap(),
    val audio: AudioSettings = AudioSettings(),
    val captions: CaptionSettings = CaptionSettings(),
    val logo: LogoSettings = LogoSettings()
) {
    val totalMs: Long = maxOf(voiceMs, cues.lastOrNull()?.endMs ?: 0L)

    /** Picture number i is shown from subtitle i's start until subtitle i+1 starts. */
    val scenes: List<Scene> = cues.mapIndexed { i, cue ->
        val start = if (i == 0) 0L else cue.startMs
        val end = if (i < cues.lastIndex) cues[i + 1].startMs else maxOf(cue.endMs, totalMs)
        Scene(i, pictures.getOrNull(i), start, maxOf(end, start), cue.text)
    }
}

/** How scene [i] comes in: the user's own choice, else the default, else a plain cut for very short scenes. */
fun Project.transitionInto(i: Int): TransitionType {
    if (i <= 0 || !settings.transitionsOn) return TransitionType.CUT
    sceneTransitions[i]?.let { return it }
    val sc = scenes.getOrNull(i) ?: return TransitionType.CUT
    return if (sc.durationMs < settings.minSceneMs) TransitionType.CUT else settings.defaultTransition
}

/** Everything the video maker needs for scenes [first]..[last] (0 based, both included). */
fun Project.requestFor(first: Int, last: Int): RenderRequest {
    val parts = scenes.subList(first, last + 1).map { sc ->
        RenderScene(
            pictureUri = sc.picture?.uri, startMs = sc.startMs, endMs = sc.endMs,
            transition = if (sc.index == first) TransitionType.CUT else transitionInto(sc.index),
            transitionMs = settings.transitionMs,
            effects = sceneEffects[sc.index] ?: emptyList(),
            pops = (scenePops[sc.index] ?: emptyList()) + autoPops(sc)
        )
    }
    val plan = AudioPlan(
        voiceBoost = audio.voiceBoost, musicSource = audio.music?.source, musicVolume = audio.musicVolume,
        duck = audio.duck, events = soundEvents(first, last)
    )
    return RenderRequest(parts, voiceUri, settings.quality.width, settings.quality.height, settings.fps, settings.zoom, settings.sharpen, plan)
}

/** The scene that is on screen at [posMs]. */
fun sceneIndexAt(scenes: List<Scene>, posMs: Long): Int {
    if (scenes.isEmpty()) return 0
    var lo = 0
    var hi = scenes.lastIndex
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (scenes[mid].startMs <= posMs) lo = mid else hi = mid - 1
    }
    return lo
}

fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** The parts of a project that the user edits scene by scene. Undo keeps copies of these. */
data class Edits(
    val transitions: Map<Int, TransitionType>,
    val effects: Map<Int, List<Effect>>,
    val pops: Map<Int, List<Pop>>,
    val sounds: Map<Int, List<SoundCue>> = emptyMap()
)

fun Project.edits() = Edits(sceneTransitions, sceneEffects, scenePops, sceneSounds)
fun Project.withEdits(e: Edits) = copy(sceneTransitions = e.transitions, sceneEffects = e.effects, scenePops = e.pops, sceneSounds = e.sounds)
