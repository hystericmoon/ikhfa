package com.example.data

import android.content.Context
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * Shared pure-Kotlin helper to open bundled `.json.gz` / `.json` assets safely
 * (AGP may auto-decompress `.gz` assets at build time) and parse JSON without `org.json`
 * so all parsers run natively in pure JVM unit tests.
 */
internal object PackAssetLoader {
    fun readAssetText(context: Context, assetPath: String): String? = runCatching {
        context.assets.open(assetPath).use { raw -> readMaybeGzipText(raw) }
    }.getOrNull()

    fun readMaybeGzipText(raw: InputStream): String {
        val buffered = BufferedInputStream(raw)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        val stream: InputStream = if (b0 == 0x1F && b1 == 0x8B) {
            GZIPInputStream(buffered)
        } else {
            buffered
        }
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}

/** Minimal recursive-descent pure-Kotlin JSON parser returning Map/List/String/Double/Boolean/null. */
internal object SimpleJson {
    fun parse(json: String): Any? = Parser(json).run {
        skipWs()
        val value = readValue()
        skipWs()
        value
    }

    private class Parser(private val s: String) {
        var i = 0
        private val n = s.length

        fun skipWs() {
            while (i < n && (s[i] == ' ' || s[i] == '\t' || s[i] == '\n' || s[i] == '\r')) i++
        }

        fun peek(): Char = if (i < n) s[i] else '\u0000'

        fun readValue(): Any? {
            skipWs()
            return when (peek()) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> {
                    i += 4; true
                }
                'f' -> {
                    i += 5; false
                }
                'n' -> {
                    i += 4; null
                }
                else -> readNumber()
            }
        }

        fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            i++ // {
            while (true) {
                skipWs()
                if (peek() == '}') {
                    i++
                    return map
                }
                val key = readString()
                skipWs()
                if (peek() == ':') i++
                val value = readValue()
                map[key] = value
                skipWs()
                if (peek() == ',') i++
                else if (peek() == '}') {
                    i++
                    return map
                } else {
                    error("Expected ',' or '}' at $i")
                }
            }
        }

        fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            i++ // [
            while (true) {
                skipWs()
                if (peek() == ']') {
                    i++
                    return list
                }
                list.add(readValue())
                skipWs()
                if (peek() == ',') i++
                else if (peek() == ']') {
                    i++
                    return list
                } else {
                    error("Expected ',' or ']' at $i")
                }
            }
        }

        fun readString(): String {
            i++ // "
            val start = i
            var hasEsc = false
            while (i < n) {
                val c = s[i]
                if (c == '\\') {
                    hasEsc = true
                    i += 2
                    continue
                }
                if (c == '"') {
                    val raw = if (!hasEsc) s.substring(start, i) else unescape(s.substring(start, i))
                    i++
                    return raw
                }
                i++
            }
            error("Unterminated string at $start")
        }

        private fun unescape(raw: String): String {
            val sb = StringBuilder(raw.length)
            var j = 0
            while (j < raw.length) {
                val c = raw[j]
                if (c == '\\' && j + 1 < raw.length) {
                    when (val nxt = raw[j + 1]) {
                        '"', '\\', '/' -> sb.append(nxt)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (j + 5 < raw.length) {
                                sb.append(raw.substring(j + 2, j + 6).toInt(16).toChar())
                                j += 4
                            }
                        }
                        else -> sb.append(nxt)
                    }
                    j += 2
                } else {
                    sb.append(c)
                    j++
                }
            }
            return sb.toString()
        }

        fun readNumber(): Double {
            val start = i
            while (i < n) {
                val c = s[i]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') i++
                else break
            }
            return s.substring(start, i).toDoubleOrNull() ?: error("Bad number at $start")
        }
    }
}
