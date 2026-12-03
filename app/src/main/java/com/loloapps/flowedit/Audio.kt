package com.loloapps.flowedit

/** The built-in sounds. They are made by the app itself, so nobody owns them and no file is needed. */
enum class BuiltinSound(val id: String, val label: String) {
    WHOOSH("whoosh", "Whoosh"), POP("pop", "Pop"), DING("ding", "Ding"), THUD("thud", "Thud"), CLICK("click", "Click")
}

/** A sound: either one of ours ("builtin:whoosh") or a file the user picked (a content:// address). */
data class SoundRef(val source: String, val name: String) {
    companion object {
        const val PREFIX = "builtin:"
        fun builtin(b: BuiltinSound) = SoundRef(PREFIX + b.id, b.label)
    }
}

/** A sound that plays [atSec] seconds into one scene. */
data class SoundCue(val id: Long, val sound: SoundRef, val atSec: Float = 0f, val volume: Float = 0.8f)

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
data class SoundEvent(val source: String, val atMs: Long, val volume: Float)

/** Everything the sound mixer needs. */
data class AudioPlan(
    val voiceBoost: Float = 1f,
    val musicSource: String? = null,
    val musicVolume: Float = 0.25f,
    val duck: Boolean = true,
    val events: List<SoundEvent> = emptyList()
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
        val t = audio.transitionSound
        if (t != null && i > first && transitionInto(i) != TransitionType.CUT) {
            out.add(SoundEvent(t.source, maxOf(0L, sc.startMs - settings.transitionMs / 2L), audio.transitionVolume))
        }
        val ps = audio.popSound
        if (ps != null) {
            for (pop in scenePops[i] ?: emptyList()) out.add(SoundEvent(ps.source, sc.startMs + (pop.startSec * 1000).toLong(), audio.popVolume))
        }
        for (cue in sceneSounds[i] ?: emptyList()) out.add(SoundEvent(cue.sound.source, sc.startMs + (cue.atSec * 1000).toLong(), cue.volume))
    }
    return out.filter { it.atMs < scenes[last].endMs }.sortedBy { it.atMs }
}
