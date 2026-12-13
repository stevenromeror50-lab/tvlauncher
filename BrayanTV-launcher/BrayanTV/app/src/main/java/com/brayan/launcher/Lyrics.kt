package com.brayan.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LyricWord(val text: String, val startMs: Long)
data class LyricLine(val timeMs: Long, val text: String, val words: List<LyricWord>)

/** Letras sincronizadas desde LRCLIB (gratis, sin cuenta). Viene por renglón; el tiempo por palabra se calcula. */
object Lyrics {
    private val cache = HashMap<String, List<LyricLine>>()
    private val stamp = Regex("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]")

    suspend fun fetch(title: String, artist: String, durationMs: Long): List<LyricLine>? =
        withContext(Dispatchers.IO) {
            val key = "$artist|$title"
            cache[key]?.let { return@withContext it }
            val synced = try { findSynced(title, artist, durationMs) } catch (e: Exception) { null }
            val lines = synced?.let { parse(it) }
            if (lines != null && lines.isNotEmpty()) cache[key] = lines
            lines
        }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun http(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 6000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "BrayanTV/1.0")
        return try {
            if (c.responseCode == 200) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally {
            c.disconnect()
        }
    }

    private fun findSynced(title: String, artist: String, durMs: Long): String? {
        val clean = title.replace(Regex("\\s*[\\(\\[].*?[\\)\\]]"), "").replace(Regex("\\s+-\\s+.*$"), "").trim()
        val dur = if (durMs > 0) "&duration=${durMs / 1000}" else ""
        val q = "track_name=${enc(title)}&artist_name=${enc(artist)}"
        val body = http("https://lrclib.net/api/get?$q$dur")
        if (body != null) {
            val o = JSONObject(body)
            if (!o.isNull("syncedLyrics")) return o.getString("syncedLyrics")
        }
        val q2 = "track_name=${enc(clean.ifEmpty { title })}&artist_name=${enc(artist)}"
        val list = http("https://lrclib.net/api/search?$q2")
        if (list != null) {
            val a = JSONArray(list)
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                if (!o.isNull("syncedLyrics")) return o.getString("syncedLyrics")
            }
        }
        return null
    }

    fun parse(txt: String): List<LyricLine> {
        val raw = ArrayList<Pair<Long, String>>()
        for (ln in txt.lines()) {
            val ms = stamp.findAll(ln).toList()
            if (ms.isEmpty()) continue
            val text = stamp.replace(ln, "").trim()
            for (m in ms) {
                val t = (m.groupValues[1].toLong() * 60000L + (m.groupValues[2].toDouble() * 1000.0).toLong())
                raw.add(t to text)
            }
        }
        raw.sortBy { it.first }
        return raw.mapIndexed { i, pair ->
            val t = pair.first
            val text = pair.second.ifBlank { "♪" }
            val end = if (i + 1 < raw.size) raw[i + 1].first else t + 8000L
            val parts = if (text == "♪") listOf(text) else text.split(" ").filter { it.isNotEmpty() }
            val span = (maxOf(1000L, end - t - 800L) * 0.88)
            val total = parts.sumOf { it.length }.coerceAtLeast(1)
            var acc = 0
            val words = parts.map { w ->
                val start = t + 250L + (span * acc / total).toLong()
                acc += w.length
                LyricWord(w, start)
            }
            LyricLine(t, text, words)
        }
    }
}
