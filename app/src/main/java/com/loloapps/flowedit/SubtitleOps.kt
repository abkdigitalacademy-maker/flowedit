package com.loloapps.flowedit

/** Editing a list of subtitles. Every function returns a new list and never changes the old one. */
object SubtitleOps {
    const val MIN_MS = 300L

    /** The subtitle that is on screen at [ms], or -1 if it is in a gap. */
    fun indexAt(cues: List<Cue>, ms: Long): Int {
        var lo = 0
        var hi = cues.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            val c = cues[mid]
            if (ms < c.startMs) hi = mid - 1 else if (ms >= c.endMs) lo = mid + 1 else return mid
        }
        return -1
    }

    /** Cuts subtitle [i] in two at [ms]. The words are shared out in proportion to the time. Null if [ms] is too near an edge. */
    fun split(cues: List<Cue>, i: Int, ms: Long): List<Cue>? {
        val c = cues.getOrNull(i) ?: return null
        if (ms - c.startMs < MIN_MS || c.endMs - ms < MIN_MS) return null
        val words = c.text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val share = (ms - c.startMs).toDouble() / (c.endMs - c.startMs)
        var cut = Math.round(words.size * share).toInt()
        if (words.size >= 2) cut = cut.coerceIn(1, words.size - 1) else cut = words.size
        val a = Cue(c.startMs, ms, words.take(cut).joinToString(" "))
        val b = Cue(ms, c.endMs, words.drop(cut).joinToString(" "))
        return cues.take(i) + a + b + cues.drop(i + 1)
    }

    /** Adds a new subtitle in the gap that holds [ms]. Null if [ms] is not in a gap. */
    fun addAt(cues: List<Cue>, ms: Long, totalMs: Long): Pair<List<Cue>, Int>? {
        if (indexAt(cues, ms) >= 0) return null
        val next = cues.indexOfFirst { it.startMs > ms }
        val at = if (next < 0) cues.size else next
        val limit = if (next < 0) maxOf(totalMs, ms + 2000L) else cues[next].startMs
        val end = minOf(ms + 2000L, limit)
        if (end - ms < 100L) return null
        return Pair(cues.take(at) + Cue(ms, end, "New subtitle") + cues.drop(at), at)
    }

    fun delete(cues: List<Cue>, i: Int): List<Cue> {
        val c = cues.getOrNull(i) ?: return cues
        val out = cues.toMutableList()
        out.removeAt(i)
        // the hole stays empty: neighbours keep their own time
        return out
    }

    /** Joins subtitle [i] with the next one. */
    fun joinNext(cues: List<Cue>, i: Int): List<Cue> {
        val a = cues.getOrNull(i) ?: return cues
        val b = cues.getOrNull(i + 1) ?: return cues
        return cues.take(i) + Cue(a.startMs, b.endMs, (a.text.trim() + " " + b.text.trim()).trim()) + cues.drop(i + 2)
    }

    fun setText(cues: List<Cue>, i: Int, text: String): List<Cue> =
        cues.mapIndexed { k, c -> if (k == i) c.copy(text = text) else c }

    /** Moves the start of subtitle [i] to [ms]. It cannot cross its neighbours. If the one before touched it, its end moves too. */
    fun moveStart(cues: List<Cue>, i: Int, ms: Long): List<Cue> {
        val c = cues.getOrNull(i) ?: return cues
        val prev = cues.getOrNull(i - 1)
        // the edge stops at the end of the box before it: it never pushes or overlaps its neighbour
        val low = prev?.endMs ?: 0L
        val high = c.endMs - MIN_MS
        if (high < low) return cues
        val s = ms.coerceIn(low, high)
        if (s == c.startMs) return cues
        val out = cues.toMutableList()
        out[i] = c.copy(startMs = s)
        return out
    }

    /** Moves the end of subtitle [i] to [ms]. It stops at the next box (or the end of the voice-over) and never moves a neighbour. */
    fun moveEnd(cues: List<Cue>, i: Int, ms: Long, totalMs: Long): List<Cue> {
        val c = cues.getOrNull(i) ?: return cues
        val next = cues.getOrNull(i + 1)
        val low = c.startMs + MIN_MS
        val high = next?.startMs ?: maxOf(totalMs, c.endMs)
        if (high < low) return cues
        val e = ms.coerceIn(low, high)
        if (e == c.endMs) return cues
        val out = cues.toMutableList()
        out[i] = c.copy(endMs = e)
        return out
    }

    /** Puts subtitles in time order and makes sure none overlaps the next (an end is cut at the next start). */
    fun tidy(cues: List<Cue>): List<Cue> {
        val sorted = cues.sortedBy { it.startMs }
        val out = ArrayList<Cue>()
        for ((k, c) in sorted.withIndex()) {
            val next = sorted.getOrNull(k + 1)
            val end = if (next != null && next.startMs < c.endMs) next.startMs else c.endMs
            if (end > c.startMs) out.add(c.copy(endMs = end))
        }
        return out
    }

    /** Every subtitle runs on until the next one starts, so no gaps are left between them. */
    fun closeGaps(cues: List<Cue>): List<Cue> =
        cues.mapIndexed { i, c -> val next = cues.getOrNull(i + 1); if (next != null && next.startMs > c.endMs) c.copy(endMs = next.startMs) else c }

    fun gapCount(cues: List<Cue>): Int = cues.indices.count { i -> val n = cues.getOrNull(i + 1); n != null && n.startMs > cues[i].endMs }

    /** Subtitles that last longer than [seconds]. */
    fun longer(cues: List<Cue>, seconds: Float): List<Int> =
        cues.indices.filter { (cues[it].endMs - cues[it].startMs) / 1000f > seconds }

    fun toSrt(cues: List<Cue>): String {
        val sb = StringBuilder()
        cues.forEachIndexed { i, c ->
            sb.append(i + 1).append('\n')
            sb.append(stamp(c.startMs)).append(" --> ").append(stamp(c.endMs)).append('\n')
            sb.append(c.text.trim()).append("\n\n")
        }
        return sb.toString()
    }

    private fun stamp(ms: Long): String {
        val t = ms.coerceAtLeast(0)
        return String.format(java.util.Locale.US, "%02d:%02d:%02d,%03d", t / 3_600_000, (t / 60_000) % 60, (t / 1000) % 60, t % 1000)
    }
}
