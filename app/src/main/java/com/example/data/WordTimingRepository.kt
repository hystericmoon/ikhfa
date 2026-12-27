package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/**
 * Start and end timestamps (in milliseconds from the beginning of an ayah's audio clip)
 * corresponding 1-to-1 to an ayah's `displayWords`.
 */
data class WordTimingSpan(
    val startMs: Int,
    val endMs: Int
)

/**
 * Playable audio clip window within a single ayah MP3.
 * A `null` [endMs] means play through the end of the ayah file.
 */
data class WordClipWindow(
    val startMs: Long,
    val endMs: Long?
)

/**
 * Contiguous memorizable phrase span inside a long ayah, derived from v2 breath pauses
 * (or Quranic waqf marks + balanced subdivision when v1 timings have no pause table).
 */
data class AyahPhraseSpan(
    val index: Int,
    val startWordIndex: Int,
    val endWordIndex: Int,
    val startMs: Long,
    val endMs: Long?
)

/**
 * Compact, immutable per-reciter word-timing table.
 * Each ayah key (`surah * 1000 + ayah`) maps to a packed `IntArray` of `[start0, end0, start1, end1, ...]`
 * to keep memory overhead minimal on mobile devices.
 */
data class ReciterWordTimings(
    val version: Int,
    val reciterId: String,
    val everyAyahFolder: String,
    val ayahCount: Int,
    val meanConfidence: Double,
    internal val packedByAyahKey: Map<Int, IntArray>,
    internal val pausesByAyahKey: Map<Int, IntArray> = emptyMap()
) {
    /**
     * Finds the active word index for `(surah, ayah)` at [positionMs] using binary search.
     *
     * - Returns `null` when the ayah has no timings, [positionMs] is negative, or playback is
     *   in leading silence before word 0 starts.
     * - Holds the current word across brief inter-word CTC gaps (`end[i] < pos < start[i + 1]`)
     *   to avoid flicker during sustained vowels/madd.
     * - Advances to `i + 1` as soon as `positionMs >= start[i + 1]`.
     */
    fun findActiveWordIndex(surah: Int, ayah: Int, positionMs: Long): Int? {
        if (positionMs < 0L) return null
        val packed = packedByAyahKey[ayahKey(surah, ayah)] ?: return null
        val wordCount = packed.size ushr 1
        if (wordCount == 0) return null
        if (positionMs < packed[0].toLong()) return null

        var lo = 0
        var hi = wordCount - 1
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (packed[mid shl 1].toLong() <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /** Returns the list of [WordTimingSpan]s for `(surah, ayah)`, or `null` if unavailable. */
    fun getAyahTimings(surah: Int, ayah: Int): List<WordTimingSpan>? {
        val packed = packedByAyahKey[ayahKey(surah, ayah)] ?: return null
        val wordCount = packed.size ushr 1
        return List(wordCount) { idx ->
            WordTimingSpan(
                startMs = packed[idx shl 1],
                endMs = packed[(idx shl 1) + 1]
            )
        }
    }

    /** Returns the sorted word indices after which natural breath pauses occur (v2 timings). */
    fun getAyahPauseIndices(surah: Int, ayah: Int): List<Int> {
        val arr = pausesByAyahKey[ayahKey(surah, ayah)] ?: return emptyList()
        return arr.toList()
    }

    private fun computeWordEndMs(packed: IntArray, wordIndex: Int): Long? {
        val wordCount = packed.size ushr 1
        if (wordIndex >= wordCount - 1) return null
        val spanEnd = packed[(wordIndex shl 1) + 1]
        val nextStart = packed[(wordIndex + 1) shl 1]
        return if (version >= 2) {
            minOf(spanEnd + 45L, nextStart - 10L).coerceAtLeast(spanEnd.toLong())
        } else {
            // v1 CTC timings end on the character frame before sustained Madd tails decay.
            val gap = nextStart - spanEnd
            if (gap > 900) {
                minOf(nextStart - 30L, spanEnd + 1_650L)
            } else {
                (nextStart - 25L).coerceAtLeast(spanEnd + 40L)
            }
        }
    }

    /** Returns the audio clip window to play a single word cleanly without clipping Madd vowels. */
    fun getWordAudioClipWindow(surah: Int, ayah: Int, wordIndex: Int): WordClipWindow? {
        val packed = packedByAyahKey[ayahKey(surah, ayah)] ?: return null
        val wordCount = packed.size ushr 1
        if (wordIndex !in 0 until wordCount) return null
        val spanStart = packed[wordIndex shl 1]
        val startMs = (spanStart - 40L).coerceAtLeast(0L)
        val endMs = computeWordEndMs(packed, wordIndex)
        return WordClipWindow(startMs = startMs, endMs = endMs)
    }

    /**
     * Returns the whisper prompt window starting at [wordIndex].
     * Tiny particles (< 320 ms) coalesce with the following word so the prompt is recognizable.
     */
    fun getWhisperWindow(surah: Int, ayah: Int, wordIndex: Int): WordClipWindow? {
        val packed = packedByAyahKey[ayahKey(surah, ayah)] ?: return null
        val wordCount = packed.size ushr 1
        if (wordIndex !in 0 until wordCount) return null
        val spanStart = packed[wordIndex shl 1]
        val spanEnd = packed[(wordIndex shl 1) + 1]
        val startMs = (spanStart - 40L).coerceAtLeast(0L)
        val endWordIndex = if (spanEnd - spanStart < 320 && wordIndex + 1 < wordCount) {
            wordIndex + 1
        } else {
            wordIndex
        }
        val rawEndMs = computeWordEndMs(packed, endWordIndex)
        val cappedEndMs = rawEndMs?.let { minOf(it, startMs + MAX_WHISPER_MS) }
        return WordClipWindow(startMs = startMs, endMs = cappedEndMs)
    }

    /**
     * Splits a long ayah (>= 8 words) into contiguous memorizable [AyahPhraseSpan]s using v2 breath
     * pauses when available, or Quranic waqf marks with even subdivision fallback for v1 timings.
     */
    fun getAyahPhraseSpans(
        surah: Int,
        ayah: Int,
        displayWords: List<String>
    ): List<AyahPhraseSpan> {
        val key = ayahKey(surah, ayah)
        val packed = packedByAyahKey[key] ?: return emptyList()
        val wordCount = packed.size ushr 1
        if (wordCount < 8 || displayWords.size != wordCount) return emptyList()

        val breakIndices = mutableListOf<Int>()
        val rawPauses = pausesByAyahKey[key]
        if (rawPauses != null && rawPauses.isNotEmpty()) {
            val sorted = rawPauses
                .filter { it in 1 until wordCount - 1 }
                .distinct()
                .sorted()
            var lastBreak = -1
            for (idx in sorted) {
                if (idx - lastBreak >= 2 && (wordCount - 1 - idx) >= 2) {
                    breakIndices.add(idx)
                    lastBreak = idx
                }
            }
        } else {
            var lastBreak = -1
            for (i in 0 until wordCount - 1) {
                if (hasWaqfMark(displayWords[i]) && (i - lastBreak) >= 3 && (wordCount - 1 - i) >= 3) {
                    breakIndices.add(i)
                    lastBreak = i
                }
            }
            // Subdivide any very long chunk (>= 14 words) evenly into ~7-word segments.
            val boundaries = mutableListOf(-1)
            boundaries.addAll(breakIndices)
            boundaries.add(wordCount - 1)
            val expanded = mutableListOf<Int>()
            for (b in 0 until boundaries.size - 1) {
                val segStart = boundaries[b] + 1
                val segEnd = boundaries[b + 1]
                val segLen = segEnd - segStart + 1
                if (segLen >= 14) {
                    val parts = ((segLen + 6) / 7).coerceAtLeast(2)
                    for (p in 1 until parts) {
                        val splitAt = segStart + (segLen * p) / parts - 1
                        if (splitAt in segStart until segEnd) {
                            expanded.add(splitAt)
                        }
                    }
                }
                if (b < boundaries.size - 2) {
                    expanded.add(segEnd)
                }
            }
            breakIndices.clear()
            breakIndices.addAll(expanded.distinct().sorted())
        }

        if (breakIndices.isEmpty()) return emptyList()

        val result = mutableListOf<AyahPhraseSpan>()
        var startWord = 0
        for (endWord in breakIndices) {
            result.add(buildPhraseSpan(result.size, startWord, endWord, wordCount, packed))
            startWord = endWord + 1
        }
        result.add(buildPhraseSpan(result.size, startWord, wordCount - 1, wordCount, packed))
        return if (result.size >= 2) result else emptyList()
    }

    private fun buildPhraseSpan(
        index: Int,
        startWord: Int,
        endWord: Int,
        wordCount: Int,
        packed: IntArray
    ): AyahPhraseSpan {
        val startMs = (packed[startWord shl 1] - 30L).coerceAtLeast(0L)
        val endMs = if (endWord < wordCount - 1) {
            val wordEnd = packed[(endWord shl 1) + 1]
            val nextStart = packed[(endWord + 1) shl 1]
            (nextStart - 25L).coerceAtLeast(wordEnd + 40L)
        } else {
            null
        }
        return AyahPhraseSpan(
            index = index,
            startWordIndex = startWord,
            endWordIndex = endWord,
            startMs = startMs,
            endMs = endMs
        )
    }

    companion object {
        internal fun ayahKey(surah: Int, ayah: Int): Int = surah * 1000 + ayah
        private const val MAX_WHISPER_MS = 2_800L
        private fun hasWaqfMark(word: String): Boolean {
            for (ch in word) {
                if (ch in '\u06D6'..'\u06DB') return true
            }
            return false
        }
    }
}

interface WordTimingRepository {
    /** Returns `true` if a bundled timing asset exists for [reciterId]. */
    fun hasTimings(reciterId: String): Boolean

    /** Lazily loads and caches word timings for [reciterId]. Returns `true` when ready to query. */
    suspend fun loadReciter(reciterId: String): Boolean

    /**
     * Returns the active word index for `(reciterId, surah, ayah, positionMs)`, or `null` when
     * no timings are loaded/available for that reciter or before the first word starts.
     */
    fun findActiveWordIndex(reciterId: String, surah: Int, ayah: Int, positionMs: Long): Int?

    /** Returns the word timing spans for `(reciterId, surah, ayah)`, or `null` if unavailable. */
    fun getAyahTimings(reciterId: String, surah: Int, ayah: Int): List<WordTimingSpan>?

    /** Returns a playable clip window for a single word, or `null` if unavailable. */
    fun getWordAudioClipWindow(reciterId: String, surah: Int, ayah: Int, wordIndex: Int): WordClipWindow? = null

    /** Returns a whisper hint clip window starting at [wordIndex], or `null` if unavailable. */
    fun getWhisperWindow(reciterId: String, surah: Int, ayah: Int, wordIndex: Int): WordClipWindow? = null

    /** Returns memorizable phrase spans for a long ayah, or empty if short/unavailable. */
    fun getAyahPhraseSpans(
        reciterId: String,
        surah: Int,
        ayah: Int,
        displayWords: List<String>
    ): List<AyahPhraseSpan> = emptyList()
}

/**
 * Pure-Kotlin streaming parser for `ikhfa-word-timings-<reciter>.json(.gz)`.
 * Avoids `org.json` (which is stubbed in pure JVM unit tests) and avoids brittle regexes
 * on Android ICU.
 */
object WordTimingParser {

    fun parseGzipStream(input: InputStream): ReciterWordTimings {
        GZIPInputStream(input).use { gzip ->
            BufferedReader(InputStreamReader(gzip, Charsets.UTF_8)).use { reader ->
                return parseJson(reader.readText())
            }
        }
    }

    fun parseJson(json: String): ReciterWordTimings {
        val scanner = JsonScanner(json)
        var version = 1
        var reciterId = ""
        var everyAyahFolder = ""
        var ayahCount = 0
        var meanConfidence = 0.0
        val packedByAyahKey = HashMap<Int, IntArray>(6300)
        val pausesByAyahKey = HashMap<Int, IntArray>()

        scanner.skipWs()
        scanner.expect('{')
        while (true) {
            scanner.skipWs()
            if (scanner.peek() == '}') {
                scanner.pos++
                break
            }
            val key = scanner.readString()
            scanner.skipWs()
            scanner.expect(':')
            scanner.skipWs()
            when (key) {
                "version" -> version = scanner.readInt()
                "reciterId" -> reciterId = scanner.readString()
                "everyAyahFolder" -> everyAyahFolder = scanner.readString()
                "ayahCount" -> ayahCount = scanner.readInt()
                "meanConfidence" -> meanConfidence = scanner.readDouble()
                "ayahs" -> scanner.readAyahsObject(packedByAyahKey)
                "pauses" -> scanner.readPausesObject(pausesByAyahKey)
                else -> scanner.skipValue()
            }
            scanner.skipWs()
            when (scanner.peek()) {
                ',' -> scanner.pos++
                '}' -> {
                    scanner.pos++
                    break
                }
                else -> throw IllegalArgumentException("Expected ',' or '}' at index ${scanner.pos}")
            }
        }

        return ReciterWordTimings(
            version = version,
            reciterId = reciterId,
            everyAyahFolder = everyAyahFolder,
            ayahCount = if (ayahCount > 0) ayahCount else packedByAyahKey.size,
            meanConfidence = meanConfidence,
            packedByAyahKey = packedByAyahKey,
            pausesByAyahKey = pausesByAyahKey
        )
    }

    private class JsonScanner(private val text: String) {
        var pos = 0
        private val len = text.length

        fun peek(): Char = if (pos < len) text[pos] else '\u0000'

        fun skipWs() {
            while (pos < len) {
                when (text[pos]) {
                    ' ', '\t', '\n', '\r' -> pos++
                    else -> return
                }
            }
        }

        fun expect(ch: Char) {
            if (pos >= len || text[pos] != ch) {
                throw IllegalArgumentException("Expected '$ch' at index $pos")
            }
            pos++
        }

        fun readString(): String {
            expect('"')
            val start = pos
            var hasEscape = false
            while (pos < len) {
                val c = text[pos]
                if (c == '\\') {
                    hasEscape = true
                    pos += 2
                    continue
                }
                if (c == '"') {
                    val raw = if (!hasEscape) {
                        text.substring(start, pos)
                    } else {
                        unescape(text.substring(start, pos))
                    }
                    pos++
                    return raw
                }
                pos++
            }
            throw IllegalArgumentException("Unterminated string starting at index $start")
        }

        private fun unescape(raw: String): String {
            val sb = StringBuilder(raw.length)
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    when (val n = raw[i + 1]) {
                        '"', '\\', '/' -> sb.append(n)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (i + 5 < raw.length) {
                                val code = raw.substring(i + 2, i + 6).toInt(16)
                                sb.append(code.toChar())
                                i += 4
                            }
                        }
                        else -> sb.append(n)
                    }
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }

        fun readInt(): Int {
            skipWs()
            var sign = 1
            if (peek() == '-') {
                sign = -1
                pos++
            }
            var value = 0
            var digits = 0
            while (pos < len) {
                val c = text[pos]
                if (c in '0'..'9') {
                    value = value * 10 + (c - '0')
                    digits++
                    pos++
                } else {
                    break
                }
            }
            if (digits == 0) {
                throw IllegalArgumentException("Expected integer at index $pos")
            }
            return sign * value
        }

        fun readDouble(): Double {
            skipWs()
            val start = pos
            while (pos < len) {
                val c = text[pos]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            return text.substring(start, pos).toDoubleOrNull()
                ?: throw IllegalArgumentException("Expected number at index $start")
        }

        fun readAyahsObject(out: MutableMap<Int, IntArray>) {
            expect('{')
            val scratch = IntArray(512)
            while (true) {
                skipWs()
                if (peek() == '}') {
                    pos++
                    return
                }
                val key = readString()
                skipWs()
                expect(':')
                skipWs()
                val packed = readTimingPairs(scratch)
                val colonIdx = key.indexOf(':')
                if (colonIdx > 0 && colonIdx < key.length - 1) {
                    val surah = key.substring(0, colonIdx).toIntOrNull()
                    val ayah = key.substring(colonIdx + 1).toIntOrNull()
                    if (surah != null && ayah != null && surah > 0 && ayah > 0) {
                        out[ReciterWordTimings.ayahKey(surah, ayah)] = packed
                    }
                }
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' in ayahs at index $pos")
                }
            }
        }

        fun readPausesObject(out: MutableMap<Int, IntArray>) {
            expect('{')
            val scratch = IntArray(64)
            while (true) {
                skipWs()
                if (peek() == '}') {
                    pos++
                    return
                }
                val key = readString()
                skipWs()
                expect(':')
                skipWs()
                val indices = readIntArray(scratch)
                val colonIdx = key.indexOf(':')
                if (colonIdx > 0 && colonIdx < key.length - 1) {
                    val surah = key.substring(0, colonIdx).toIntOrNull()
                    val ayah = key.substring(colonIdx + 1).toIntOrNull()
                    if (surah != null && ayah != null && surah > 0 && ayah > 0 && indices.isNotEmpty()) {
                        out[ReciterWordTimings.ayahKey(surah, ayah)] = indices
                    }
                }
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' in pauses at index $pos")
                }
            }
        }

        private fun readIntArray(initialBuffer: IntArray): IntArray {
            expect('[')
            var buf = initialBuffer
            var count = 0
            while (true) {
                skipWs()
                if (peek() == ']') {
                    pos++
                    return buf.copyOf(count)
                }
                val value = readInt()
                if (count >= buf.size) {
                    buf = buf.copyOf(buf.size * 2)
                }
                buf[count++] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return buf.copyOf(count)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' in int array at index $pos")
                }
            }
        }

        private fun readTimingPairs(initialBuffer: IntArray): IntArray {
            expect('[')
            var buf = initialBuffer
            var count = 0
            while (true) {
                skipWs()
                if (peek() == ']') {
                    pos++
                    return buf.copyOf(count)
                }
                expect('[')
                val startMs = readInt()
                skipWs()
                expect(',')
                val endMs = readInt()
                skipWs()
                expect(']')
                if (count + 2 > buf.size) {
                    buf = buf.copyOf(buf.size * 2)
                }
                buf[count++] = startMs
                buf[count++] = endMs
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return buf.copyOf(count)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' in timing array at index $pos")
                }
            }
        }

        fun skipValue() {
            skipWs()
            when (peek()) {
                '"' -> readString()
                '{' -> skipBalanced('{', '}')
                '[' -> skipBalanced('[', ']')
                't' -> pos += 4 // true
                'f' -> pos += 5 // false
                'n' -> pos += 4 // null
                else -> readDouble()
            }
        }

        private fun skipBalanced(open: Char, close: Char) {
            expect(open)
            var depth = 1
            while (pos < len && depth > 0) {
                val c = text[pos]
                when (c) {
                    '"' -> {
                        readString()
                        continue
                    }
                    open -> depth++
                    close -> depth--
                }
                pos++
            }
        }
    }
}

/**
 * Offline asset-backed [WordTimingRepository].
 * Reads compact gzipped JSON files from `app/src/main/assets/timings/` using Java's built-in
 * [GZIPInputStream] (zero extra dependencies) and lazily caches parsed reciters in memory.
 */
class AssetWordTimingRepository(
    private val context: Context
) : WordTimingRepository {

    private sealed interface CacheEntry {
        data class Loaded(val timings: ReciterWordTimings) : CacheEntry
        data object Missing : CacheEntry
    }

    private val loadMutex = Mutex()
    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private val availableAssets: Set<String> by lazy {
        runCatching { context.assets.list(TIMINGS_DIR)?.toSet().orEmpty() }
            .getOrDefault(emptySet())
    }

    private fun resolveAssetFileName(reciterId: String): String? {
        if (reciterId.isBlank()) return null
        val candidates = listOf(
            "ikhfa-word-timings-$reciterId.json.gz",
            "ikhfa-word-timings-$reciterId.json",
            "$reciterId.json.gz",
            "$reciterId.json"
        )
        return candidates.firstOrNull { it in availableAssets }
    }

    override fun hasTimings(reciterId: String): Boolean = resolveAssetFileName(reciterId) != null

    override suspend fun loadReciter(reciterId: String): Boolean {
        val existing = cache[reciterId]
        if (existing != null) return existing is CacheEntry.Loaded

        return loadMutex.withLock {
            val rechecked = cache[reciterId]
            if (rechecked != null) return@withLock rechecked is CacheEntry.Loaded

            val fileName = resolveAssetFileName(reciterId)
            if (fileName == null) {
                cache[reciterId] = CacheEntry.Missing
                return@withLock false
            }

            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("$TIMINGS_DIR/$fileName").use { raw ->
                        val buffered = java.io.BufferedInputStream(raw)
                        buffered.mark(2)
                        val b0 = buffered.read()
                        val b1 = buffered.read()
                        buffered.reset()
                        val isGzip = (b0 == 0x1F && b1 == 0x8B)
                        if (isGzip) {
                            WordTimingParser.parseGzipStream(buffered)
                        } else {
                            BufferedReader(InputStreamReader(buffered, Charsets.UTF_8)).use { reader ->
                                WordTimingParser.parseJson(reader.readText())
                            }
                        }
                    }
                }.getOrNull()
            }

            if (parsed != null && parsed.packedByAyahKey.isNotEmpty()) {
                cache[reciterId] = CacheEntry.Loaded(parsed)
                true
            } else {
                cache[reciterId] = CacheEntry.Missing
                false
            }
        }
    }

    override fun findActiveWordIndex(
        reciterId: String,
        surah: Int,
        ayah: Int,
        positionMs: Long
    ): Int? {
        val entry = cache[reciterId] as? CacheEntry.Loaded ?: return null
        return entry.timings.findActiveWordIndex(surah, ayah, positionMs)
    }

    override fun getAyahTimings(
        reciterId: String,
        surah: Int,
        ayah: Int
    ): List<WordTimingSpan>? {
        val entry = cache[reciterId] as? CacheEntry.Loaded ?: return null
        return entry.timings.getAyahTimings(surah, ayah)
    }

    override fun getWordAudioClipWindow(
        reciterId: String,
        surah: Int,
        ayah: Int,
        wordIndex: Int
    ): WordClipWindow? {
        val entry = cache[reciterId] as? CacheEntry.Loaded ?: return null
        return entry.timings.getWordAudioClipWindow(surah, ayah, wordIndex)
    }

    override fun getWhisperWindow(
        reciterId: String,
        surah: Int,
        ayah: Int,
        wordIndex: Int
    ): WordClipWindow? {
        val entry = cache[reciterId] as? CacheEntry.Loaded ?: return null
        return entry.timings.getWhisperWindow(surah, ayah, wordIndex)
    }

    override fun getAyahPhraseSpans(
        reciterId: String,
        surah: Int,
        ayah: Int,
        displayWords: List<String>
    ): List<AyahPhraseSpan> {
        val entry = cache[reciterId] as? CacheEntry.Loaded ?: return emptyList()
        return entry.timings.getAyahPhraseSpans(surah, ayah, displayWords)
    }

    private companion object {
        const val TIMINGS_DIR = "timings"
    }
}
