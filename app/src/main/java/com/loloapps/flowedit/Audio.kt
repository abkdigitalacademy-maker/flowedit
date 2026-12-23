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
data class SoundCue(val id: Long, val sound: SoundRef, val atSec: Float = 0f, val volume: Float = 0.8f, val durSec: Float = 0f, val fadeIn: Float = 0f, val fadeOut: Float = 0f, val offsetSec: Float = 0f, val loop: Boolean = false)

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
/** How one caption looks: letters, outline, shadow, box behind and the highlighted word. [x], [y] = centre as a share of the frame. */
data class CaptionLook(
    val size: Float = 0.7f,
    val colour: Int = 0xFFFFFFFF.toInt(),
    val font: PopFont = PopFont.BOLD,
    val x: Float = 0.5f,
    val y: Float = 0.86f,
    val edge: Boolean = true,
    val edgeColour: Int = 0xFF000000.toInt(),
    val shadow: Boolean = false,
    val shadowColour: Int = 0xFF000000.toInt(),
    val shadowBlur: Float = 0.5f,
    val box: Boolean = false,
    val boxColour: Int = 0xFF000000.toInt(),
    val boxAlpha: Float = 0.7f,
    val hilite: Boolean = false,
    val hiliteColour: Int = 0xFFFFEB3B.toInt(),
    /** How many lines show at once (0 = the whole caption). A long caption then shows in pages, inside the same scene. */
    val lines: Int = 0
)

/** Captions for the whole video: on or off, the look every caption shares, and "apply to all". */
data class CaptionSettings(
    val on: Boolean = false,
    val look: CaptionLook = CaptionLook(),
    /** While on, every change to one caption is given to all captions. */
    val applyAll: Boolean = false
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
const val CAPTION_MAX_WORDS = 120

/** The id of the pop that shows caption [cue]; [k] is 0 for the whole caption or 1.. for the word-by-word pops. */
fun captionPopId(cue: Int, k: Int): Long = -(1000L + cue * 100L + k)

/** Which caption a pop id belongs to, or -1 if it is not a caption pop. */
fun captionCueOf(id: Long): Int = if (id <= -1000L) (((-id) - 1000L) / 100L).toInt() else -1

/** Where each word starts and ends in [text] (character positions, end included). */
fun wordSpans(text: String): List<IntRange> {
    val out = ArrayList<IntRange>()
    var i = 0
    while (i < text.length) {
        while (i < text.length && text[i].isWhitespace()) i++
        val s = i
        while (i < text.length && !text[i].isWhitespace()) i++
        if (i > s) out.add(s until i)
    }
    return out
}

/** The look of caption number [cue]: its own if it has one, otherwise the look every caption shares. */
fun Project.captionLook(cue: Int): CaptionLook = captionOwn[cue] ?: captions.look

/** The longest caption (most letters). [skip] = how many longer ones to pass over first (for the next-longest button). */
fun Project.longestCue(skip: Int = 0): Int {
    val order = cues.indices.filter { cues[it].text.isNotBlank() }.sortedByDescending { cues[it].text.trim().length }
    return if (order.isEmpty()) -1 else order[skip % order.size]
}

/** Cuts a caption into pages of [lines] lines (about how many letters fit on a line at this letter size). */
fun captionPages(text: String, lines: Int, size: Float): List<String> {
    val cpl = (26.6f / size.coerceAtLeast(0.3f)).toInt().coerceIn(10, 80)
    val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val pages = ArrayList<String>()
    var cur = StringBuilder()
    var lineLen = 0
    var lineCount = 1
    for (w in words) {
        if (cur.isEmpty()) { cur.append(w); lineLen = w.length; lineCount = 1; continue }
        if (lineLen + 1 + w.length <= cpl) { cur.append(' ').append(w); lineLen += 1 + w.length }
        else if (lineCount < lines) { cur.append(' ').append(w); lineLen = w.length; lineCount++ }
        else { pages.add(cur.toString()); cur = StringBuilder(w); lineLen = w.length; lineCount = 1 }
    }
    if (cur.isNotEmpty()) pages.add(cur.toString())
    return if (pages.isEmpty()) listOf(text) else pages
}

fun Project.autoPops(sc: Scene, showCaption: Int = -1): List<Pop> {
    val out = ArrayList<Pop>()
    if (captions.on) {
        // SRT mode: scene i holds subtitle i. Normal mode: every subtitle that overlaps the scene is shown.
        val list: List<Pair<Int, Cue>> =
            if (mode == ProjectMode.NORMAL) cues.withIndex().filter { it.value.endMs > sc.startMs && it.value.startMs < sc.endMs }.map { Pair(it.index, it.value) }
            else cues.getOrNull(sc.index)?.let { listOf(Pair(sc.index, it)) } ?: emptyList()
        for ((ci, cue) in list) {
            val text = cue.text.trim()
            if (text.isBlank()) continue
            val look = captionLook(ci)
            val startMs = maxOf(cue.startMs, sc.startMs)
            val endMs = if (mode == ProjectMode.NORMAL) minOf(cue.endMs, sc.endMs) else cue.endMs
            val startSec = ((startMs - sc.startMs) / 1000f).coerceAtLeast(0f)
            val durSec = ((endMs - startMs) / 1000f).coerceAtLeast(0.3f)
            fun pop(k: Int, txt: String, t: Float, d: Float, from: Int, to: Int, hold: Boolean) = Pop(
                id = captionPopId(ci, k), kind = PopKind.TEXT, text = txt, colour = look.colour, x = look.x, y = look.y, size = look.size,
                startSec = t, durSec = d, anim = PopAnim.NONE, hold = hold, font = look.font, edge = look.edge, edgeColour = look.edgeColour,
                shadow = look.shadow, shadowColour = look.shadowColour, shadowBlur = look.shadowBlur,
                box = look.box, boxColour = look.boxColour, boxAlpha = look.boxAlpha,
                hiliteFrom = from, hiliteTo = to, hiliteColour = look.hiliteColour
            )
            val pages = if (look.lines in 1..3) captionPages(text, look.lines, look.size) else listOf(text)
            if (showCaption == ci) { out.add(pop(0, pages[0], 0f, 1000f, -1, -1, true)); continue }
            val totalLetters = pages.sumOf { it.length }.coerceAtLeast(1).toFloat()
            var pageAt = 0f
            var n = 1
            for ((pi, page) in pages.withIndex()) {
                val pageDur = if (pi == pages.lastIndex) (durSec - pageAt).coerceAtLeast(0.1f) else page.length / totalLetters * durSec
                val spans = if (look.hilite) wordSpans(page) else emptyList()
                if (spans.size in 2..CAPTION_MAX_WORDS) {
                    // one pop for every moment a new word starts, so the spoken word is coloured. They follow each other with no gap or fade.
                    val total = spans.sumOf { (it.last - it.first + 1) }.toFloat()
                    var at = 0f
                    for ((k, sp) in spans.withIndex()) {
                        val share = if (k == spans.lastIndex) (pageDur - at).coerceAtLeast(0.05f) else (sp.last - sp.first + 1) / total * pageDur
                        out.add(pop(n++, page, startSec + pageAt + at, share, k, k, true))
                        at += share
                    }
                } else out.add(pop(n++, page, startSec + pageAt, pageDur, -1, -1, pages.size > 1))
                pageAt += pageDur
            }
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
            val at0 = sc.startMs + (ef.startSec * 1000).toLong()
            val endAt = if (len > 0L) at0 + len else sc.endMs
            val one = if (ef.soundLoop && es.source.startsWith(SoundRef.PREFIX))
                try { com.loloapps.flowedit.render.BuiltinSounds.make(es.source.removePrefix(SoundRef.PREFIX)).size * 1000L / com.loloapps.flowedit.render.BuiltinSounds.RATE } catch (e: Throwable) { 0L }
            else 0L
            if (one >= 150L) {
                var t = at0
                var n = 0
                while (t < endAt && n < 60) {
                    val seg = minOf(one, endAt - t)
                    out.add(SoundEvent(es.source, t, ef.soundVol, seg, 0L, if (t + one >= endAt) minOf(400L, seg / 2) else 0L))
                    t += one
                    n++
                }
            } else {
                // never longer than the effect, or the scene when the effect lasts the whole scene
                val cap = (endAt - at0).coerceAtLeast(200L)
                out.add(SoundEvent(es.source, at0, ef.soundVol, cap, 0L, minOf(400L, cap / 2)))
            }
        }
        for (cue in sceneSounds[i] ?: emptyList()) {
            val at0 = sc.startMs + (cue.atSec * 1000).toLong()
            val one = if (cue.loop && cue.sound.source.startsWith(SoundRef.PREFIX))
                try { com.loloapps.flowedit.render.BuiltinSounds.make(cue.sound.source.removePrefix(SoundRef.PREFIX)).size * 1000L / com.loloapps.flowedit.render.BuiltinSounds.RATE } catch (e: Throwable) { 0L }
            else 0L
            if (one >= 150L) {
                var t = at0
                var n = 0
                while (t < sc.endMs && n < 60) {
                    val seg = minOf(one, sc.endMs - t)
                    out.add(SoundEvent(cue.sound.source, t, cue.volume, seg, 0L, if (t + one >= sc.endMs) minOf(400L, seg / 2) else 0L))
                    t += one
                    n++
                }
                continue
            }
            val room = (sc.endMs - at0).coerceAtLeast(200L)
            val maxMs = if (cue.loop || cue.durSec <= 0f) room else minOf((cue.durSec * 1000f).toLong(), room)
            out.add(SoundEvent(cue.sound.source, sc.startMs + (cue.atSec * 1000).toLong(), cue.volume, maxMs, (cue.fadeIn * 1000f).toLong(), (cue.fadeOut * 1000f).toLong(), (cue.offsetSec * 1000f).toLong()))
        }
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
