package com.loloapps.flowedit

/** One picture the user chose. [uri] is a content:// address kept as text so it can be saved. */
data class Picture(
    val uri: String, val name: String, val durationMs: Long = 3000L,
    /** A video clip instead of a still picture. [clipMs] is the clip's own length. */
    val video: Boolean = false, val clipMs: Long = 0L,
    /** 1 = normal speed. [startMs] is where in the clip it starts. */
    val speed: Float = 1f, val reverse: Boolean = false, val startMs: Long = 0L,
    /** Width divided by height of the picture or clip (0 = not known yet). */
    val aspect: Float = 0f,
    /** A clip whose own sound is switched off. */
    val mute: Boolean = false
)

/** One timed line from the subtitle file. */
data class Cue(val startMs: Long, val endMs: Long, val text: String)

/** One scene of the video: a picture shown for a stretch of the voice-over. */
data class Scene(val index: Int, val picture: Picture?, val startMs: Long, val endMs: Long, val text: String) {
    val durationMs: Long get() = endMs - startMs
}

/** One line of the notes checklist. */
data class CheckItem(val id: Long, val text: String, val done: Boolean = false)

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
    /** Captions that have a look of their own (key = subtitle number). */
    val captionOwn: Map<Int, CaptionLook> = emptyMap(),
    val logo: LogoSettings = LogoSettings(),
    val mode: ProjectMode = ProjectMode.SRT,
    val sceneLooks: Map<Int, SceneLook> = emptyMap(),
    val sceneMasks: Map<Int, MaskSpec> = emptyMap(),
    /** The notes page of this project: free text, and a checklist. */
    val noteText: String = "",
    val noteItems: List<CheckItem> = emptyList()
) {
    val totalMs: Long = if (mode == ProjectMode.NORMAL) pictures.sumOf { it.durationMs }
    else maxOf(voiceMs, cues.lastOrNull()?.endMs ?: 0L)

    /** SRT mode: picture number i is shown from subtitle i's start until subtitle i+1 starts. Normal mode: one scene per picture. */
    val scenes: List<Scene> = if (mode == ProjectMode.NORMAL) {
        var at = 0L
        pictures.mapIndexed { i, pic ->
            val start = at
            at += pic.durationMs
            Scene(i, pic, start, at, "")
        }
    } else cues.mapIndexed { i, cue ->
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
    if (sc.durationMs < settings.minSceneMs) return TransitionType.CUT
    return if (settings.randomTransitions) TransitionType.random(i, settings.seed, settings.transitionPool) else settings.defaultTransition
}

/** Everything the video maker needs for scenes [first]..[last] (0 based, both included). */
/** The scene ranges of the parts when the video is cut every [targetSec] seconds (cuts always fall between scenes). */
fun Project.partRanges(targetSec: Int): List<IntRange> {
    if (scenes.isEmpty()) return emptyList()
    if (targetSec <= 0) return listOf(0..scenes.lastIndex)
    val target = targetSec * 1000L
    val out = ArrayList<IntRange>()
    var start = 0
    var acc = 0L
    for (i in scenes.indices) {
        val d = scenes[i].endMs - scenes[i].startMs
        if (i > start && acc + d / 2 > target) { out.add(start until i); start = i; acc = 0L }
        acc += d
    }
    out.add(start..scenes.lastIndex)
    if (out.size > 1) {
        val lastR = out.last()
        val dur = scenes[lastR.last].endMs - scenes[lastR.first].startMs
        if (dur < target * 0.3) {
            val prev = out[out.size - 2]
            out.removeAt(out.size - 1)
            out[out.size - 1] = prev.first..lastR.last
        }
    }
    return out
}

/** The shape of the finished video when the setting is "Same as my video": the shape of the first scene. */
fun Project.canvasShape(): VideoShape {
    val a = scenes.firstOrNull()?.picture?.aspect ?: 0f
    return if (a <= 0f || a > 1.15f) VideoShape.LANDSCAPE else if (a < 0.87f) VideoShape.PORTRAIT else VideoShape.SQUARE
}

/** The shape the finished video will have. */
fun Project.effectiveShape(): VideoShape = if (settings.shape == VideoShape.AUTO) canvasShape() else settings.shape

/** Width divided by height of the finished video. */
fun Project.canvasAspect(): Float = when (effectiveShape()) {
    VideoShape.PORTRAIT -> 9f / 16f
    VideoShape.PORTRAIT45 -> 4f / 5f
    VideoShape.PORTRAIT34 -> 3f / 4f
    VideoShape.SQUARE -> 1f
    else -> 16f / 9f
}

fun Project.requestFor(first: Int, last: Int, partIndex: Int = 1, partCount: Int = 1): RenderRequest {
    val parts = scenes.subList(first, last + 1).map { sc ->
        RenderScene(
            pictureUri = sc.picture?.uri, startMs = sc.startMs, endMs = sc.endMs,
            clip = sc.picture?.takeIf { it.video && it.clipMs > 0L },
            transition = if (sc.index == first) TransitionType.CUT else transitionInto(sc.index),
            transitionMs = settings.transitionMs,
            effects = sceneEffects[sc.index] ?: emptyList(),
            pops = (scenePops[sc.index] ?: emptyList()) + autoPops(sc),
            look = sceneLooks[sc.index] ?: SceneLook(),
            mask = sceneMasks[sc.index]
        )
    }
    val plan = AudioPlan(
        voiceBoost = audio.voiceBoost, musicSource = audio.music?.source, musicVolume = audio.musicVolume,
        duck = audio.duck, events = soundEvents(first, last),
        clips = if (!settings.clipSound) emptyList() else parts.mapNotNull { rs ->
            val c = rs.clip ?: return@mapNotNull null
            if (c.mute || c.reverse || c.speed != 1f) null
            else ClipAudio(c.uri, c.startMs, minOf(rs.durationMs, VideoFrames.playedMs(c)), rs.startMs)
        }
    )
    val qw = settings.quality.width
    val qh = settings.quality.height
    val shape = effectiveShape()
    val (outW, outH) = when (shape) {
        VideoShape.PORTRAIT -> qh to qw
        VideoShape.SQUARE -> qh to qh
        VideoShape.PORTRAIT45 -> qh to ((qh * 5 / 4) and 1.inv())
        VideoShape.PORTRAIT34 -> qh to ((qh * 4 / 3) and 1.inv())
        else -> qw to qh
    }
    val badge = if (shape == VideoShape.LANDSCAPE) null else {
        val label = settings.showPartLabel && partCount > 1
        if (settings.title.isBlank() && !label) null
        else Badge(settings.title.trim(), settings.titleSec, partIndex, partCount, settings.badgeColour, label)
    }
    return RenderRequest(parts, voiceUri, outW, outH, settings.fps, settings.zoom, settings.sharpen, plan, shape, settings.fitBackground, badge, settings.blurAmount, settings.focus, settings.bgColour, settings.bgImage, settings.sharpExport)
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

/** The parts of a project that the user edits scene by scene. Undo keeps copies of these. [pictures] is only kept when the edit changed it. */
data class Edits(
    val transitions: Map<Int, TransitionType>,
    val effects: Map<Int, List<Effect>>,
    val pops: Map<Int, List<Pop>>,
    val sounds: Map<Int, List<SoundCue>> = emptyMap(),
    val looks: Map<Int, SceneLook> = emptyMap(),
    val masks: Map<Int, MaskSpec> = emptyMap(),
    val pictures: List<Picture>? = null,
    val captions: CaptionSettings? = null,
    val captionOwn: Map<Int, CaptionLook>? = null,
    val cues: List<Cue>? = null
)

fun Project.edits(withPictures: Boolean = false) =
    Edits(sceneTransitions, sceneEffects, scenePops, sceneSounds, sceneLooks, sceneMasks, if (withPictures) pictures else null, captions, captionOwn, cues)

fun Project.withEdits(e: Edits) = copy(
    sceneTransitions = e.transitions, sceneEffects = e.effects, scenePops = e.pops, sceneSounds = e.sounds,
    sceneLooks = e.looks, sceneMasks = e.masks, pictures = e.pictures ?: pictures,
    captions = e.captions ?: captions, captionOwn = e.captionOwn ?: captionOwn, cues = e.cues ?: cues
)
