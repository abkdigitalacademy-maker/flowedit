package com.loloapps.flowedit

import android.content.Context
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream
import kotlin.math.min

/** One word the voice said, with the time it was said. */
class SpokenWord(val text: String, val startMs: Long, val endMs: Long)

/** The small offline English speech model (about 40 MB). It is downloaded once, the first time it is needed. */
object SpeechModel {
    private const val NAME = "vosk-model-small-en-us-0.15"
    private const val URL_ZIP = "https://alphacephei.com/vosk/models/$NAME.zip"

    private fun root(ctx: Context) = File(ctx.filesDir, "speech")
    fun dir(ctx: Context) = File(root(ctx), NAME)
    private fun marker(ctx: Context) = File(root(ctx), "$NAME.ok")
    fun ready(ctx: Context): Boolean = marker(ctx).exists() && File(dir(ctx), "am").exists()

    /** Downloads and unpacks the model. Returns null if all went well, otherwise a short reason. */
    fun download(ctx: Context, progress: (Float) -> Unit, cancelled: () -> Boolean): String? {
        val zip = File(ctx.cacheDir, "$NAME.zip")
        try {
            root(ctx).mkdirs()
            var conn: HttpURLConnection? = null
            var url = URL(URL_ZIP)
            for (hop in 0 until 5) {
                val c = url.openConnection() as HttpURLConnection
                c.connectTimeout = 20000
                c.readTimeout = 30000
                c.instanceFollowRedirects = false
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: return "bad redirect"
                    url = URL(url, loc)
                    c.disconnect()
                    continue
                }
                if (code != 200) return "server answered $code"
                conn = c
                break
            }
            val c = conn ?: return "too many redirects"
            val total = c.contentLengthLong.takeIf { it > 0 } ?: 40_000_000L
            c.inputStream.use { ins ->
                zip.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        if (cancelled()) return "cancelled"
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        progress((done.toFloat() / total).coerceIn(0f, 0.95f))
                    }
                }
            }
            c.disconnect()
            dir(ctx).deleteRecursively()
            val rootCanon = root(ctx).canonicalPath
            ZipInputStream(BufferedInputStream(FileInputStream(zip))).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    val target = File(root(ctx), e.name)
                    if (!target.canonicalPath.startsWith(rootCanon + File.separator)) continue
                    if (e.isDirectory) { target.mkdirs(); continue }
                    target.parentFile?.mkdirs()
                    target.outputStream().use { o -> z.copyTo(o) }
                }
            }
            if (!File(dir(ctx), "am").exists()) return "the model did not unpack"
            marker(ctx).writeText("ok")
            progress(1f)
            return null
        } catch (e: Exception) {
            return e.message ?: "no internet"
        } finally {
            zip.delete()
        }
    }
}

/** Listens to the voice-over on the phone and writes down every word with its time. */
object SpeechWords {
    private const val TARGET = 16000

    fun recognize(ctx: Context, pcm: File, rate: Int, progress: (Float) -> Unit, cancelled: () -> Boolean): List<SpokenWord>? {
        val cache = File(ctx.cacheDir, "words_${pcm.name}_${pcm.length()}.txt")
        readCache(cache)?.let { return it }
        // The speech library is reached by name, so the app still builds and runs (with the older pause method) if it is ever missing.
        var model: Any? = null
        var rec: Any? = null
        try {
            val modelCls = Class.forName("org.vosk.Model")
            val recCls = Class.forName("org.vosk.Recognizer")
            val mdl = modelCls.getConstructor(String::class.java).newInstance(SpeechModel.dir(ctx).absolutePath)
            model = mdl
            val r = recCls.getConstructor(modelCls, java.lang.Float.TYPE).newInstance(mdl, TARGET.toFloat())
            rec = r
            recCls.getMethod("setWords", java.lang.Boolean.TYPE).invoke(r, true)
            val accept = recCls.getMethod("acceptWaveForm", ByteArray::class.java, Integer.TYPE)
            val getResult = recCls.getMethod("getResult")
            val getFinal = recCls.getMethod("getFinalResult")
            val words = ArrayList<SpokenWord>()
            val total = pcm.length().coerceAtLeast(2L)
            var read = 0L
            val step = rate.toDouble() / TARGET
            val inBuf = ByteArray(rate * 2) // exactly one second per block, so no drift builds up
            FileInputStream(pcm).buffered(1 shl 16).use { ins ->
                val tmpIn = ShortArray(rate + 1)
                var prevSample = 0.0
                while (true) {
                    if (cancelled()) return null
                    var n = 0
                    while (n < inBuf.size) {
                        val r = ins.read(inBuf, n, inBuf.size - n)
                        if (r < 0) break
                        n += r
                    }
                    if (n <= 1) break
                    val cnt = n / 2
                    for (i in 0 until cnt) tmpIn[i] = ((inBuf[2 * i].toInt() and 0xFF) or (inBuf[2 * i + 1].toInt() shl 8)).toShort()
                    // area-average resampling from [rate] to 16000
                    val outCount = Math.round(cnt * TARGET.toDouble() / rate).toInt().coerceAtLeast(0)
                    val outBytes = ByteArray(outCount * 2)
                    for (o in 0 until outCount) {
                        val a = o * step
                        val b = minOf(cnt.toDouble(), a + step)
                        var i0 = a.toInt()
                        val i1 = min(cnt, Math.ceil(b).toInt())
                        var sum = 0.0
                        var wsum = 0.0
                        while (i0 < i1) {
                            val lo = maxOf(a, i0.toDouble())
                            val hi = minOf(b, (i0 + 1).toDouble())
                            val w = hi - lo
                            if (w > 0) { sum += tmpIn[i0] * w; wsum += w }
                            i0++
                        }
                        val v = (if (wsum > 0) sum / wsum else prevSample).toInt().coerceIn(-32768, 32767)
                        prevSample = v.toDouble()
                        outBytes[2 * o] = (v and 0xFF).toByte()
                        outBytes[2 * o + 1] = ((v shr 8) and 0xFF).toByte()
                    }
                    if (outCount > 0) {
                        if (accept.invoke(r, outBytes, outBytes.size) as Boolean) collect(getResult.invoke(r) as String, words)
                    }
                    read += n
                    progress((read.toFloat() / total).coerceIn(0f, 1f))
                }
            }
            collect(getFinal.invoke(r) as String, words)
            if (words.isEmpty()) return null
            writeCache(cache, words)
            return words
        } catch (e: Throwable) {
            return null
        } finally {
            try { rec?.let { it.javaClass.getMethod("close").invoke(it) } } catch (e: Throwable) { }
            try { model?.let { it.javaClass.getMethod("close").invoke(it) } } catch (e: Throwable) { }
        }
    }

    private fun collect(json: String, out: MutableList<SpokenWord>) {
        try {
            val arr = JSONObject(json).optJSONArray("result") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(SpokenWord(o.getString("word"), (o.getDouble("start") * 1000).toLong(), (o.getDouble("end") * 1000).toLong()))
            }
        } catch (e: Exception) { }
    }

    private fun writeCache(f: File, words: List<SpokenWord>) {
        try {
            f.bufferedWriter().use { w -> for (x in words) w.write("${x.startMs}\t${x.endMs}\t${x.text}\n") }
        } catch (e: Exception) { }
    }

    private fun readCache(f: File): List<SpokenWord>? {
        if (!f.exists()) return null
        return try {
            val l = f.readLines().mapNotNull { line ->
                val p = line.split('\t')
                if (p.size < 3) null else SpokenWord(p[2], p[0].toLong(), p[1].toLong())
            }
            if (l.isEmpty()) null else l
        } catch (e: Exception) { null }
    }
}

/** Puts each piece of the script where its words are really spoken. */
object WordAlign {
    private class Tok(val piece: Int, val word: String)

    private fun norm(w: String): String {
        val sb = StringBuilder()
        for (c in w.lowercase()) {
            if (c.isLetterOrDigit()) sb.append(c) else if (c == '\'' || c == '’') sb.append('\'')
        }
        return sb.toString().trim('\'')
    }

    private fun lev(a: String, b: String): Int {
        if (a == b) return 0
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]
            d[0] = i
            for (j in 1..b.length) {
                val t = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = t
            }
        }
        return d[b.length]
    }

    private fun cost(a: String, b: String): Float {
        if (a == b) return 0f
        val m = maxOf(a.length, b.length)
        val l = lev(a, b)
        return if (l <= maxOf(1, m / 4) && m >= 4) 0.35f else 1f
    }

    /** One cue per piece of the script, or null if the voice and the script do not match well enough. */
    fun align(script: String, spoken: List<SpokenWord>, totalMs: Long, splitAtCommas: Boolean): List<Cue>? {
        val pieces = ScriptAlign.pieces(script, splitAtCommas)
        if (pieces.isEmpty() || spoken.isEmpty()) return null
        val toks = ArrayList<Tok>()
        for ((k, p) in pieces.withIndex()) for (w in p.split(Regex("\\s+"))) {
            val nw = norm(w)
            if (nw.isNotEmpty()) toks.add(Tok(k, nw))
        }
        val n = toks.size
        val rec = spoken.map { norm(it.text) }
        val m = rec.size
        if (n < 3 || m < 3 || n.toLong() * m > 30_000_000L) return null

        // edit-distance alignment of the script words against the spoken words
        val w = m + 1
        val dp = FloatArray((n + 1) * w)
        val tr = ByteArray((n + 1) * w)
        for (j in 1..m) { dp[j] = j.toFloat(); tr[j] = 2 }
        for (i in 1..n) {
            dp[i * w] = i.toFloat(); tr[i * w] = 1
            for (j in 1..m) {
                val c = cost(toks[i - 1].word, rec[j - 1])
                var best = dp[(i - 1) * w + (j - 1)] + c
                var t: Byte = 0
                val up = dp[(i - 1) * w + j] + 1f
                if (up < best) { best = up; t = 1 }
                val left = dp[i * w + (j - 1)] + 1f
                if (left < best) { best = left; t = 2 }
                dp[i * w + j] = best
                tr[i * w + j] = t
            }
        }
        val link = IntArray(n) { -1 }
        var good = 0
        var i = n
        var j = m
        while (i > 0 && j > 0) {
            when (tr[i * w + j].toInt()) {
                0 -> { link[i - 1] = j - 1; if (cost(toks[i - 1].word, rec[j - 1]) < 1f) good++; i--; j-- }
                1 -> i--
                else -> j--
            }
        }
        if (good < n * 0.4) return null

        // time of every script word: real where it was heard, spread evenly in between
        val start = DoubleArray(n)
        val end = DoubleArray(n)
        val anchor = BooleanArray(n)
        for (a in 0 until n) if (link[a] >= 0) {
            start[a] = spoken[link[a]].startMs.toDouble(); end[a] = spoken[link[a]].endMs.toDouble(); anchor[a] = true
        }
        val anchors = (0 until n).filter { anchor[it] }
        if (anchors.isEmpty()) return null
        val avg = 300.0
        var prevA = -1
        for (a in anchors + listOf(n)) {
            for (x in prevA + 1 until a) {
                if (prevA < 0 && a < n) {
                    val k = a - x
                    start[x] = maxOf(0.0, start[a] - k * avg); end[x] = maxOf(0.0, start[a] - (k - 1) * avg)
                } else if (a >= n) {
                    val k = x - prevA
                    start[x] = minOf(totalMs.toDouble(), end[prevA] + (k - 1) * avg); end[x] = minOf(totalMs.toDouble(), end[prevA] + k * avg)
                } else {
                    val f0 = (x - prevA).toDouble() / (a - prevA)
                    val f1 = (x - prevA + 1.0) / (a - prevA)
                    start[x] = end[prevA] + (start[a] - end[prevA]) * f0
                    end[x] = end[prevA] + (start[a] - end[prevA]) * f1
                }
            }
            prevA = a
        }

        // first and last word of each piece
        val first = IntArray(pieces.size) { -1 }
        val lastTok = IntArray(pieces.size) { -1 }
        for ((idx, t) in toks.withIndex()) { if (first[t.piece] < 0) first[t.piece] = idx; lastTok[t.piece] = idx }
        val cues = ArrayList<Cue>()
        val used = (0 until pieces.size).filter { first[it] >= 0 }
        for ((pos, k) in used.withIndex()) {
            val s = maxOf(0.0, start[first[k]] - 40.0)
            val e = end[lastTok[k]]
            val nextStart = if (pos + 1 < used.size) maxOf(0.0, start[first[used[pos + 1]]] - 40.0) else Double.NaN
            val endMs = if (nextStart.isNaN()) minOf(totalMs.toDouble(), e + 250.0)
            else if (nextStart - e < 700.0) nextStart else e + 200.0
            val sMs = s.toLong()
            cues.add(Cue(sMs, maxOf(sMs + 200L, endMs.toLong()).coerceAtMost(maxOf(totalMs, sMs + 200L)), pieces[k]))
        }
        // make sure they never overlap
        for (x in 0 until cues.size - 1) {
            val c = cues[x]; val nx = cues[x + 1]
            if (c.endMs > nx.startMs) cues[x] = c.copy(endMs = maxOf(c.startMs + 100L, nx.startMs))
        }
        return cues
    }
}
