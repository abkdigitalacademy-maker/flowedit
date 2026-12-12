package com.loloapps.flowedit

import kotlin.math.abs

/**
 * Makes subtitles out of a written script and the pauses in the voice-over.
 * The script is cut into short pieces at punctuation. Each cut is then placed on one of the real pauses,
 * choosing the pauses so that every piece lasts about as long as its letters suggest.
 */
object ScriptAlign {
    private val pieceSoft = Regex("""[^.,;:?!]+[.,;:?!]+["”']?|[^.,;:?!]+$""")
    private val pieceHard = Regex("""[^.?!]+[.?!]+["”']?|[^.?!]+$""")

    /** Cuts the script into pieces. Short pieces (under 3 words) are joined to the next one. */
    fun pieces(script: String, splitAtCommas: Boolean = true): List<String> {
        val piece = if (splitAtCommas) pieceSoft else pieceHard
        val paragraphs = script.replace("\r", "").split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
        val units = ArrayList<String>()
        for (p in paragraphs) {
            for (m in piece.findAll(p.replace('\n', ' '))) {
                val u = m.value.trim()
                if (u.isNotEmpty()) units.add(u)
            }
        }
        val merged = ArrayList<String>()
        var i = 0
        while (i < units.size) {
            var u = units[i]
            while (u.split(Regex("\\s+")).size < 3 && i + 1 < units.size) {
                i++
                u = u + " " + units[i]
            }
            merged.add(u)
            i++
        }
        return merged
    }

    private fun weight(u: String): Int {
        var n = 0
        var digits = 0
        for (c in u) {
            if (c.isLetter()) n++ else if (c.isDigit()) digits++
        }
        // A number such as 1453 is spoken as "fourteen fifty-three", so it counts for more than its digits.
        return (n + digits * 4).coerceAtLeast(1)
    }

    /** Returns the cues, one per piece, covering 0..[totalMs]. */
    fun align(script: String, pauses: List<Pair<Long, Long>>, totalMs: Long, splitAtCommas: Boolean = true): List<Cue> {
        val units = pieces(script, splitAtCommas)
        val n = units.size
        if (n == 0) return emptyList()
        if (n == 1) return listOf(Cue(0L, totalMs, units[0]))
        val chars = IntArray(n) { weight(units[it]) }
        val strong = BooleanArray(n) { units[it].trimEnd('"', '”', '\'').lastOrNull()?.let { ch -> ch == '.' || ch == '?' || ch == '!' } == true }
        val m = pauses.size

        // Speech time that has passed before each pause.
        val cum = DoubleArray(m)
        var speech = 0.0
        var prev = 0.0
        for (j in 0 until m) {
            val s = pauses[j].first / 1000.0
            val e = pauses[j].second / 1000.0
            speech += maxOf(0.0, s - prev)
            cum[j] = speech
            prev = e
        }
        speech += maxOf(0.0, totalMs / 1000.0 - prev)
        val speechTotal = speech
        val perChar = speechTotal / chars.sum()
        // how long one letter takes, for each piece; starts the same everywhere and is refined below
        val rate = DoubleArray(n) { perChar }

        fun between(j0: Int, j1: Int): Double {
            val a = if (j0 < 0) 0.0 else cum[j0]
            val b = if (j1 >= m) speechTotal else cum[j1]
            return b - a
        }
        fun unitCost(k: Int, dur: Double): Double {
            val exp = chars[k] * rate[k]
            return abs(dur - exp) / (exp + 0.6)
        }
        fun pausePenalty(k: Int, j: Int): Double {
            val d = (pauses[j].second - pauses[j].first) / 1000.0
            return if (strong[k]) maxOf(0.0, 0.35 - d) * 3 else maxOf(0.0, 0.15 - d) * 1.5
        }

        var bounds: DoubleArray? = null
        if (m >= n - 1) bounds = dynamic(n, m, ::between, ::unitCost, ::pausePenalty, pauses)
        // The voice is slower in some places and faster in others. Look at how fast it went around each piece
        // in the first answer, then place the cuts again using that local speed.
        if (bounds != null && n >= 12) {
            val first: DoubleArray = bounds
            val raw = DoubleArray(n) { k ->
                val s = if (k == 0) 0.0 else first[k - 1]
                val e = if (k < n - 1) first[k] else totalMs / 1000.0
                maxOf(0.0, e - s) / chars[k]
            }
            val wholeMean = (totalMs / 1000.0) / chars.sum()
            val scale = if (wholeMean > 0.0) perChar / wholeMean else 1.0
            for (k in 0 until n) {
                val lo = maxOf(0, k - 5)
                val hi = minOf(n - 1, k + 5)
                val w = raw.slice(lo..hi).sorted()
                val local = w[w.size / 2] * scale
                rate[k] = (0.4 * perChar + 0.6 * local).coerceIn(perChar * 0.5, perChar * 2.0)
            }
            val second = dynamic(n, m, ::between, ::unitCost, ::pausePenalty, pauses)
            if (second != null) bounds = second
        }
        if (bounds == null) {
            // Not enough pauses: spread the cuts by the length of the text.
            val total = chars.sum().toDouble()
            var run = 0.0
            bounds = DoubleArray(n - 1) { k -> run += chars[k]; run / total * totalMs / 1000.0 }
        }
        val out = ArrayList<Cue>()
        var start = 0L
        for (k in 0 until n) {
            val end = if (k < n - 1) (bounds[k] * 1000).toLong() else totalMs
            out.add(Cue(start, maxOf(start, end), units[k]))
            start = maxOf(start, end)
        }
        return out
    }

    private fun dynamic(
        n: Int, m: Int,
        between: (Int, Int) -> Double, unitCost: (Int, Double) -> Double, pausePenalty: (Int, Int) -> Double,
        pauses: List<Pair<Long, Long>>
    ): DoubleArray? {
        val inf = 1e18
        val window = 45
        val best = Array(n) { DoubleArray(m) { inf } }
        val back = Array(n) { IntArray(m) { -1 } }
        for (j in 0 until m) best[0][j] = unitCost(0, between(-1, j)) + pausePenalty(0, j)
        for (k in 1 until n - 1) {
            for (j in k until m) {
                var bj = inf
                var bp = -1
                for (jp in maxOf(k - 1, j - window) until j) {
                    val v = best[k - 1][jp]
                    if (v >= inf) continue
                    val c = v + unitCost(k, between(jp, j))
                    if (c < bj) { bj = c; bp = jp }
                }
                if (bp >= 0) {
                    best[k][j] = bj + pausePenalty(k, j)
                    back[k][j] = bp
                }
            }
        }
        var bestEnd = inf
        var bj = -1
        for (j in (n - 2) until m) {
            val v = best[n - 2][j]
            if (v >= inf) continue
            val c = v + unitCost(n - 1, between(j, m))
            if (c < bestEnd) { bestEnd = c; bj = j }
        }
        if (bj < 0) return null
        val js = IntArray(n - 1)
        var j = bj
        for (k in n - 2 downTo 0) {
            js[k] = j
            j = if (k > 0) back[k][j] else -1
        }
        return DoubleArray(n - 1) { (pauses[js[it]].first + pauses[js[it]].second) / 2000.0 }
    }
}
