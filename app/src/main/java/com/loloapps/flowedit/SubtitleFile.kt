package com.loloapps.flowedit

/** Reads the text of an .srt file into timed lines. */
object SubtitleFile {
    private val timing = Regex("""(\d+):(\d{1,2}):(\d{1,2})[,.](\d{1,3})\s*-->\s*(\d+):(\d{1,2}):(\d{1,2})[,.](\d{1,3})""")

    fun parse(raw: String): List<Cue> {
        val text = raw.removePrefix("﻿").replace("\r\n", "\n").replace('\r', '\n')
        val cues = ArrayList<Cue>()
        for (block in text.split(Regex("\n{2,}"))) {
            val lines = block.trim().split('\n')
            val at = lines.indexOfFirst { timing.containsMatchIn(it) }
            if (at < 0) continue
            val g = timing.find(lines[at])?.groupValues ?: continue
            val start = toMs(g[1], g[2], g[3], g[4])
            val end = toMs(g[5], g[6], g[7], g[8])
            val body = lines.drop(at + 1).joinToString(" ") { it.trim() }.trim()
            cues.add(Cue(start, maxOf(start, end), body))
        }
        return cues.sortedBy { it.startMs }
    }

    private fun toMs(h: String, m: String, s: String, f: String): Long =
        h.toLong() * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1000 + f.padEnd(3, '0').take(3).toLong()
}
