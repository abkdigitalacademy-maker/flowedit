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
    val voiceMs: Long = 0L
) {
    val totalMs: Long = maxOf(voiceMs, cues.lastOrNull()?.endMs ?: 0L)

    /** Picture number i is shown from subtitle i's start until subtitle i+1 starts. */
    val scenes: List<Scene> = cues.mapIndexed { i, cue ->
        val start = if (i == 0) 0L else cue.startMs
        val end = if (i < cues.lastIndex) cues[i + 1].startMs else maxOf(cue.endMs, totalMs)
        Scene(i, pictures.getOrNull(i), start, maxOf(end, start), cue.text)
    }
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
