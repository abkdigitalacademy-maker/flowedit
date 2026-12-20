package com.loloapps.flowedit

/** What a built-in sound is good for. */
enum class SoundKind { TRANSITION, SCENE, POP }

/** One of the built-in sounds. They are made by the app itself, so nobody owns them and no file is needed. */
data class BuiltinSound(val id: String, val label: String, val kind: SoundKind, val group: String)

/** A sound: either one of ours ("builtin:whoosh") or a file the user picked (a content:// address). */
data class SoundRef(val source: String, val name: String) {
    companion object {
        const val PREFIX = "builtin:"
        fun builtin(b: BuiltinSound) = SoundRef(PREFIX + b.id, b.label)
    }
}

/** A sound that plays [atSec] seconds into one scene. */
data class SoundCue(val id: Long, val sound: SoundRef, val atSec: Float = 0f, val volume: Float = 0.8f, val durSec: Float = 0f, val fadeIn: Float = 0f, val fadeOut: Float = 0f, val offsetSec: Float = 0f)

/** Sound settings for the whole video. */
data class AudioSettings(
    /** 1 = the voice-over as it is, higher = louder. */
    val voiceBoost: Float = 1f,
    val music: SoundRef? = null,
    val musicVolume: Float = 0.25f,
    /** Turn the music down while the voice is speaking. */
    val duck: Boolean = true,
    val transitionSound: SoundRef? = null,
    val transitionVolume: Float = 0.6f,
    /** When no sound is chosen for transitions, give every transition a different one (picked by the app). */
    val randomTransitionSound: Boolean = true,
    val popSound: SoundRef? = null,
    val popVolume: Float = 0.6f
)

/** Subtitles burned into the picture, taken from the subtitle file. */
data class CaptionSettings(
    val on: Boolean = false,
    val size: Float = 0.7f,
    val colour: Int = 0xFFFFFFFF.toInt(),
    /** 0 = bottom, 1 = middle, 2 = top */
    val place: Int = 0
)

/** A small picture that stays in one corner during the whole video. */
data class LogoSettings(
    val uri: String? = null,
    val name: String? = null,
    /** 0 top left, 1 top right, 2 bottom left, 3 bottom right */
    val corner: Int = 1,
    val size: Float = 0.12f,
    val opacity: Float = 0.85f
)

/** One sound to put in the finished video. [atMs] counts from the start of the whole project. */
data class SoundEvent(val source: String, val atMs: Long, val volume: Float, val maxMs: Long = 0L, val fadeInMs: Long = 0L, val fadeOutMs: Long = 0L, val offsetMs: Long = 0L)

/** The own sound of a video clip, to play from [srcStartMs] of the clip for [durMs], starting [atMs] into the project. */
data class ClipAudio(val uri: String, val srcStartMs: Long, val durMs: Long, val atMs: Long)

/** Everything the sound mixer needs. */
data class AudioPlan(
    val voiceBoost: Float = 1f,
    val musicSource: String? = null,
    val musicVolume: Float = 0.25f,
    val duck: Boolean = true,
    val events: List<SoundEvent> = emptyList(),
    val clips: List<ClipAudio> = emptyList()
)

/** Captions and the logo are drawn as ordinary pops, so the preview and the video show them the same way. */
fun Project.autoPops(sc: Scene): List<Pop> {
    val out = ArrayList<Pop>()
    if (captions.on) {
        val y = when (captions.place) { 1 -> 0.5f; 2 -> 0.12f; else -> 0.86f }
        // SRT mode: scene i holds subtitle i. Normal mode: every subtitle that overlaps the scene is shown.
        val list: List<Pair<Int, Cue>> =
            if (mode == ProjectMode.NORMAL) cues.withIndex().filter { it.value.endMs > sc.startMs && it.value.startMs < sc.endMs }.map { Pair(it.index, it.value) }
            else cues.getOrNull(sc.index)?.let { listOf(Pair(sc.index, it)) } ?: emptyList()
        for ((k, cue) in list.withIndex()) {
            if (cue.second.text.isBlank()) continue
            val startMs = maxOf(cue.second.startMs, sc.startMs)
            val endMs = if (mode == ProjectMode.NORMAL) minOf(cue.second.endMs, sc.endMs) else cue.second.endMs
            out.add(
                Pop(
                    id = -(1000L + sc.index * 100L + k), kind = PopKind.TEXT, text = cue.second.text.trim(), colour = captions.colour,
                    x = 0.5f, y = y, size = captions.size,
                    startSec = ((startMs - sc.startMs) / 1000f).coerceAtLeast(0f),
                    durSec = ((endMs - startMs) / 1000f).coerceAtLeast(0.3f), anim = PopAnim.NONE
                )
            )
        }
    }
    if (settings.watermark) {
        out.add(
            Pop(
                id = -2L, kind = PopKind.TEXT, text = "FlowEdit", colour = 0xFFFFFFFF.toInt(), size = 0.45f, opacity = 0.55f,
                anchor = if (settings.watermarkCorner in 0..3) settings.watermarkCorner else if (logo.uri != null && logo.corner == 2) 3 else 2, startSec = 0f, durSec = sc.durationMs / 1000f + 2f, anim = PopAnim.NONE
            )
        )
    }
    val uri = logo.uri
    if (uri != null) {
        out.add(
            Pop(
                id = -1L, kind = PopKind.PICTURE, imageUri = uri, size = logo.size, opacity = logo.opacity,
                anchor = logo.corner, startSec = 0f, durSec = sc.durationMs / 1000f + 2f, anim = PopAnim.NONE
            )
        )
    }
    return out
}

/** All the sounds that play in scenes [first]..[last], placed on the project's own clock. */
fun Project.soundEvents(first: Int, last: Int): List<SoundEvent> {
    val out = ArrayList<SoundEvent>()
    for (i in first..last) {
        val sc = scenes[i]
        if (i > first && transitionInto(i) != TransitionType.CUT) {
            val t = audio.transitionSound?.source
                ?: if (audio.randomTransitionSound) randomTransitionSoundId(i, settings.seed, settings.soundPool) else null
            if (t != null) out.add(SoundEvent(t, maxOf(0L, sc.startMs - settings.transitionMs / 2L), audio.transitionVolume))
        }
        val ps = audio.popSound
        for (pop in scenePops[i] ?: emptyList()) {
            val src = if (pop.mute) null else (pop.sound ?: ps)?.source
            if (src != null) out.add(SoundEvent(src, sc.startMs + (pop.startSec * 1000).toLong(), if (pop.soundVol >= 0f) pop.soundVol else audio.popVolume))
        }
        for (ef in sceneEffects[i] ?: emptyList()) {
            val es = ef.sound ?: continue
            val len = if (ef.durSec > 0f) (ef.durSec * 1000f).toLong() else 0L
            out.add(SoundEvent(es.source, sc.startMs + (ef.startSec * 1000).toLong(), ef.soundVol, len, 0L, if (len > 0L) minOf(400L, len / 2) else 0L))
        }
        for (cue in sceneSounds[i] ?: emptyList()) out.add(SoundEvent(cue.sound.source, sc.startMs + (cue.atSec * 1000).toLong(), cue.volume, (cue.durSec * 1000f).toLong(), (cue.fadeIn * 1000f).toLong(), (cue.fadeOut * 1000f).toLong(), (cue.offsetSec * 1000f).toLong()))
    }
    return out.filter { it.atMs < scenes[last].endMs }.sortedBy { it.atMs }
}

/** The same scene always gets the same random sound until the seed changes ("Re-roll"). */
fun randomTransitionSoundId(sceneIndex: Int, seed: Int, only: Set<String> = emptySet()): String {
    val nice = setOf("Smooth", "Whooshes", "Paper and camera")
    val all = com.loloapps.flowedit.render.BuiltinSounds.list.filter { it.kind == SoundKind.TRANSITION }
    val pool = all.filter { it.id in only }.ifEmpty { all.filter { it.group in nice }.ifEmpty { all } }
    val h = ((sceneIndex * 2654435761L + seed * 40503L + 12345L) ushr 3) and 0x7fffffffL
    return SoundRef.PREFIX + pool[(h % pool.size).toInt()].id
}
