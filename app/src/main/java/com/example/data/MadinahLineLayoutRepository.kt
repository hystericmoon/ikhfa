package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Exact printed Madinah 15-line layout for a single page (1..604),
 * mapping each (surah, ayah, 0-based wordIndex) to its 1-based printed line number (1..15),
 * plus optional 1:1 word-aligned Rasm Imla'i and Indo-Pak display forms.
 */
data class MadinahPageLineMap(
    val pageNumber: Int,
    val wordLineNumbers: Map<Triple<Int, Int, Int>, Int>,
    val ayahMarkerLines: Map<Pair<Int, Int>, Int> = emptyMap(),
    val imlaeiWords: Map<Triple<Int, Int, Int>, String> = emptyMap(),
    val indopakWords: Map<Triple<Int, Int, Int>, String> = emptyMap()
)

interface MadinahLineLayoutRepository {
    /** [scriptStyle] limits which bundled word assets are loaded; null loads all of them. */
    suspend fun getPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle? = null): MadinahPageLineMap?

    /** The result [getPageLineMap] would give, if it is already in memory. */
    fun peekPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle? = null): MadinahPageLineMap? = null
    suspend fun getBundledImlaeiWords(surah: Int, ayah: Int): List<String>?
}

/**
 * Resolves exact printed Madinah 15-line word breaks and 1:1 word-aligned Imla'i/IndoPak text:
 * 1. In-memory cache
 * 2. Optional bundled `assets/madinah_15line_map.json` and `assets/quran_imlaei.json`
 * 3. Local persistent cache in `filesDir/madinah_15line_cache/page_<N>.json`
 * 4. Quran.com API v4 page-line fetch (cached locally once retrieved)
 * 5. Graceful null return offline so UI falls back to `QuranScriptFormatter.partitionIntoMadinahLines`
 */
class DefaultMadinahLineLayoutRepository(
    private val context: Context,
    private val httpClient: OkHttpClient
) : MadinahLineLayoutRepository {

    private enum class Scripts { NONE, IMLAEI, INDOPAK, ALL }

    private val memoryCache = ConcurrentHashMap<Int, MadinahPageLineMap>()
    private val enrichedCache = ConcurrentHashMap<Pair<Int, Scripts>, MadinahPageLineMap>()
    private val assetLoadMutex = Mutex()
    private val imlaeiAssetMutex = Mutex()
    private val indopakAssetMutex = Mutex()

    @Volatile
    private var bundledMapChecked = false

    @Volatile
    private var bundledPageMaps: Map<Int, MadinahPageLineMap> = emptyMap()

    @Volatile
    private var bundledImlaeiChecked = false

    @Volatile
    private var bundledImlaeiByAyah: Map<Pair<Int, Int>, List<String>> = emptyMap()

    @Volatile
    private var bundledIndopakChecked = false

    @Volatile
    private var bundledIndopakByAyah: Map<Pair<Int, Int>, List<String>> = emptyMap()

    private val cacheDir: File by lazy {
        File(context.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
    }

    override suspend fun getPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle?): MadinahPageLineMap? {
        val clamped = pageNumber.coerceIn(1, 604)
        val scripts = scriptsFor(scriptStyle)
        enrichedCache[clamped to scripts]?.let { return it }
        val base = loadBasePageLineMap(clamped) ?: return null
        val enriched = enrichWithBundledScripts(base, scripts)
        enrichedCache[clamped to scripts] = enriched
        return enriched
    }

    override fun peekPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle?): MadinahPageLineMap? {
        val clamped = pageNumber.coerceIn(1, 604)
        val scripts = scriptsFor(scriptStyle)
        enrichedCache[clamped to scripts]?.let { return it }
        if (scripts != Scripts.NONE) return null
        return bundledPageMaps[clamped] ?: memoryCache[clamped]
    }

    private fun scriptsFor(style: ScriptStyle?): Scripts = when (style) {
        null -> Scripts.ALL
        ScriptStyle.LPMQ -> Scripts.IMLAEI
        ScriptStyle.INDO_PAK -> Scripts.INDOPAK
        else -> Scripts.NONE
    }

    private suspend fun loadBasePageLineMap(clamped: Int): MadinahPageLineMap? {
        memoryCache[clamped]?.let { return it }

        ensureBundledLineMapChecked()
        bundledPageMaps[clamped]?.let { assetMap ->
            memoryCache[clamped] = assetMap
            return assetMap
        }

        val loaded = withContext(Dispatchers.IO) {
            val diskFile = File(cacheDir, "page_$clamped.json")
            val cached = if (diskFile.exists()) {
                runCatching { parseCachedPageLineMap(diskFile.readText()) }.getOrNull()
            } else {
                null
            }
            // Fetch from Quran.com API v4 and cache locally for instant offline reuse
            cached?.takeIf { it.wordLineNumbers.isNotEmpty() }
                ?: fetchAndCacheFromQuranCom(clamped, diskFile)
        }
        if (loaded == null || loaded.wordLineNumbers.isEmpty()) return null
        memoryCache[clamped] = loaded
        return loaded
    }

    override suspend fun getBundledImlaeiWords(surah: Int, ayah: Int): List<String>? {
        ensureBundledImlaeiChecked()
        return bundledImlaeiByAyah[surah to ayah]
    }

    private suspend fun enrichWithBundledScripts(
        map: MadinahPageLineMap,
        scripts: Scripts
    ): MadinahPageLineMap {
        if (scripts == Scripts.NONE) return map
        val useImlaei = scripts == Scripts.IMLAEI || scripts == Scripts.ALL
        val useIndopak = scripts == Scripts.INDOPAK || scripts == Scripts.ALL
        if (useImlaei) ensureBundledImlaeiChecked()
        if (useIndopak) ensureBundledIndopakChecked()
        val imlaeiByAyah = if (useImlaei) bundledImlaeiByAyah else emptyMap()
        val indopakByAyah = if (useIndopak) bundledIndopakByAyah else emptyMap()
        if (imlaeiByAyah.isEmpty() && indopakByAyah.isEmpty()) return map

        return withContext(Dispatchers.Default) { mergeScripts(map, imlaeiByAyah, indopakByAyah) }
    }

    private fun mergeScripts(
        map: MadinahPageLineMap,
        imlaeiByAyah: Map<Pair<Int, Int>, List<String>>,
        indopakByAyah: Map<Pair<Int, Int>, List<String>>
    ): MadinahPageLineMap {
        val mergedImlaei = LinkedHashMap(map.imlaeiWords)
        val mergedIndopak = LinkedHashMap(map.indopakWords)
        val ayahsOnPage = map.wordLineNumbers.keys.map { it.first to it.second }.toSet()

        for ((s, a) in ayahsOnPage) {
            imlaeiByAyah[s to a]?.forEachIndexed { idx, w ->
                if (w.isNotBlank()) mergedImlaei[Triple(s, a, idx)] = w
            }
            indopakByAyah[s to a]?.forEachIndexed { idx, w ->
                if (w.isNotBlank()) mergedIndopak[Triple(s, a, idx)] = w
            }
        }
        return if (mergedImlaei.size == map.imlaeiWords.size && mergedIndopak.size == map.indopakWords.size) {
            map
        } else {
            map.copy(imlaeiWords = mergedImlaei, indopakWords = mergedIndopak)
        }
    }

    private suspend fun ensureBundledLineMapChecked() {
        if (bundledMapChecked) return
        assetLoadMutex.withLock {
            if (bundledMapChecked) return
            bundledPageMaps = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(BUNDLED_LINE_MAP_ASSET).bufferedReader().use { reader ->
                        parseBundledLineMapJson(reader.readText())
                    }
                }.getOrDefault(emptyMap())
            }
            bundledMapChecked = true
        }
    }

    private suspend fun ensureBundledImlaeiChecked() {
        if (bundledImlaeiChecked) return
        imlaeiAssetMutex.withLock {
            if (bundledImlaeiChecked) return
            bundledImlaeiByAyah = loadBundledWordAsset(BUNDLED_IMLAEI_ASSET)
            bundledImlaeiChecked = true
        }
    }

    private suspend fun ensureBundledIndopakChecked() {
        if (bundledIndopakChecked) return
        indopakAssetMutex.withLock {
            if (bundledIndopakChecked) return
            bundledIndopakByAyah = loadBundledWordAsset(BUNDLED_INDOPAK_ASSET)
            bundledIndopakChecked = true
        }
    }

    private suspend fun loadBundledWordAsset(assetName: String): Map<Pair<Int, Int>, List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(assetName).bufferedReader().use { reader ->
                    parseBundledImlaeiJson(reader.readText())
                }
            }.getOrDefault(emptyMap())
        }

    private fun fetchAndCacheFromQuranCom(pageNumber: Int, diskFile: File): MadinahPageLineMap? {
        val url = "https://api.quran.com/api/v4/verses/by_page/$pageNumber" +
            "?words=true&word_fields=line_number,text_imlaei,text_indopak&per_page=50"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val parsed = parseQuranComPageResponse(pageNumber, body) ?: return null
                if (parsed.wordLineNumbers.isNotEmpty()) {
                    runCatching {
                        diskFile.writeText(serializePageLineMap(parsed))
                    }
                }
                parsed
            }
        }.getOrNull()
    }

    companion object {
        const val BUNDLED_LINE_MAP_ASSET = "madinah_15line_map.json"
        const val BUNDLED_IMLAEI_ASSET = "quran_imlaei.json"
        const val BUNDLED_INDOPAK_ASSET = "quran_indopak.json"
        private const val CACHE_DIR_NAME = "madinah_15line_cache"

        /**
         * Parses Quran.com API v4 `/verses/by_page/{page}?words=true&word_fields=line_number,text_imlaei,text_indopak`
         */
        internal fun parseQuranComPageResponse(pageNumber: Int, rawJson: String): MadinahPageLineMap? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val verses = root.optJSONArray("verses") ?: return null
            val wordLines = LinkedHashMap<Triple<Int, Int, Int>, Int>()
            val markerLines = LinkedHashMap<Pair<Int, Int>, Int>()
            val imlaeiWords = LinkedHashMap<Triple<Int, Int, Int>, String>()
            val indopakWords = LinkedHashMap<Triple<Int, Int, Int>, String>()

            for (vIdx in 0 until verses.length()) {
                val verse = verses.optJSONObject(vIdx) ?: continue
                val keyParts = verse.optString("verse_key").split(":")
                if (keyParts.size != 2) continue
                val surah = keyParts[0].toIntOrNull() ?: continue
                val ayah = keyParts[1].toIntOrNull() ?: continue
                val words = verse.optJSONArray("words") ?: continue

                var wordIdx = 0
                for (wIdx in 0 until words.length()) {
                    val wordObj = words.optJSONObject(wIdx) ?: continue
                    val lineNum = wordObj.optInt("line_number", 0)
                    val charType = wordObj.optString("char_type_name", "word")
                    if (charType == "end") {
                        if (lineNum in 1..15) {
                            markerLines[surah to ayah] = lineNum
                        }
                        continue
                    }
                    if (lineNum in 1..15) {
                        val coord = Triple(surah, ayah, wordIdx)
                        wordLines[coord] = lineNum
                        val imlaei = wordObj.optString("text_imlaei", "").trim()
                        if (imlaei.isNotEmpty()) {
                            imlaeiWords[coord] = imlaei
                        }
                        val indopak = wordObj.optString("text_indopak", "").trim()
                        if (indopak.isNotEmpty()) {
                            indopakWords[coord] = indopak
                        }
                    }
                    wordIdx++
                }
            }

            if (wordLines.isEmpty()) return null
            return MadinahPageLineMap(
                pageNumber = pageNumber,
                wordLineNumbers = wordLines,
                ayahMarkerLines = markerLines,
                imlaeiWords = imlaeiWords,
                indopakWords = indopakWords
            )
        }

        internal fun serializePageLineMap(map: MadinahPageLineMap): String {
            val root = JSONObject()
            root.put("page", map.pageNumber)
            val wordsArr = JSONArray()
            map.wordLineNumbers.forEach { (coord, line) ->
                val obj = JSONObject()
                obj.put("s", coord.first)
                obj.put("a", coord.second)
                obj.put("w", coord.third)
                obj.put("l", line)
                map.imlaeiWords[coord]?.let { obj.put("im", it) }
                map.indopakWords[coord]?.let { obj.put("ip", it) }
                wordsArr.put(obj)
            }
            root.put("words", wordsArr)

            val markersObj = JSONObject()
            map.ayahMarkerLines.forEach { (sa, line) ->
                markersObj.put("${sa.first}:${sa.second}", line)
            }
            root.put("markers", markersObj)
            return root.toString()
        }

        internal fun parseCachedPageLineMap(rawJson: String): MadinahPageLineMap? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val page = root.optInt("page", 0)
            if (page !in 1..604) return null
            val wordsArr = root.optJSONArray("words") ?: return null
            val wordLines = LinkedHashMap<Triple<Int, Int, Int>, Int>()
            val imlaeiWords = LinkedHashMap<Triple<Int, Int, Int>, String>()
            val indopakWords = LinkedHashMap<Triple<Int, Int, Int>, String>()
            for (i in 0 until wordsArr.length()) {
                val obj = wordsArr.optJSONObject(i) ?: continue
                val s = obj.optInt("s", 0)
                val a = obj.optInt("a", 0)
                val w = obj.optInt("w", -1)
                val l = obj.optInt("l", 0)
                if (s > 0 && a > 0 && w >= 0 && l in 1..15) {
                    val coord = Triple(s, a, w)
                    wordLines[coord] = l
                    val im = obj.optString("im", "").trim()
                    if (im.isNotEmpty()) imlaeiWords[coord] = im
                    val ip = obj.optString("ip", "").trim()
                    if (ip.isNotEmpty()) indopakWords[coord] = ip
                }
            }
            val markerLines = LinkedHashMap<Pair<Int, Int>, Int>()
            val markersObj = root.optJSONObject("markers")
            if (markersObj != null) {
                val keys = markersObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parts = key.split(":")
                    if (parts.size == 2) {
                        val s = parts[0].toIntOrNull()
                        val a = parts[1].toIntOrNull()
                        val l = markersObj.optInt(key, 0)
                        if (s != null && a != null && l in 1..15) {
                            markerLines[s to a] = l
                        }
                    }
                }
            }
            if (wordLines.isEmpty()) return null
            return MadinahPageLineMap(
                pageNumber = page,
                wordLineNumbers = wordLines,
                ayahMarkerLines = markerLines,
                imlaeiWords = imlaeiWords,
                indopakWords = indopakWords
            )
        }

        /**
         * Parses an optional bundled `assets/madinah_15line_map.json`.
         * Supports `{ "pages": { "1": { "1:1": [2,2,2,2] } } }` or `{ "1": { "1:1": [2,2,2,2] } }`.
         */
        internal fun parseBundledLineMapJson(rawJson: String): Map<Int, MadinahPageLineMap> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyMap()
            val pagesObj = root.optJSONObject("pages") ?: root
            val result = LinkedHashMap<Int, MadinahPageLineMap>()
            val pageKeys = pagesObj.keys()
            while (pageKeys.hasNext()) {
                val pKey = pageKeys.next()
                val pageNum = pKey.toIntOrNull() ?: continue
                if (pageNum !in 1..604) continue
                val pageEntry = pagesObj.optJSONObject(pKey) ?: continue
                val wordLines = LinkedHashMap<Triple<Int, Int, Int>, Int>()
                val markerLines = LinkedHashMap<Pair<Int, Int>, Int>()
                val verseKeys = pageEntry.keys()
                while (verseKeys.hasNext()) {
                    val vk = verseKeys.next()
                    val parts = vk.split(":")
                    if (parts.size != 2) continue
                    val s = parts[0].toIntOrNull() ?: continue
                    val a = parts[1].toIntOrNull() ?: continue
                    val arr = pageEntry.optJSONArray(vk) ?: continue
                    var lastLine = 0
                    for (idx in 0 until arr.length()) {
                        val line = arr.optInt(idx, 0)
                        if (line in 1..15) {
                            wordLines[Triple(s, a, idx)] = line
                            lastLine = line
                        }
                    }
                    if (lastLine in 1..15) {
                        markerLines[s to a] = lastLine
                    }
                }
                if (wordLines.isNotEmpty()) {
                    result[pageNum] = MadinahPageLineMap(
                        pageNumber = pageNum,
                        wordLineNumbers = wordLines,
                        ayahMarkerLines = markerLines
                    )
                }
            }
            return result
        }

        /**
         * Parses an optional bundled 1:1 word-aligned `assets/quran_imlaei.json`.
         * Supports `{ "1:1": ["بِسْمِ", "اللَّهِ", ...] }` or `[{"surah":1,"ayah":1,"words":[...]}]`.
         */
        internal fun parseBundledImlaeiJson(rawJson: String): Map<Pair<Int, Int>, List<String>> {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return emptyMap()
            val result = LinkedHashMap<Pair<Int, Int>, List<String>>()
            if (trimmed.startsWith("[")) {
                val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyMap()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val s = obj.optInt("surah", 0)
                    val a = obj.optInt("ayah", 0)
                    val wordsArr = obj.optJSONArray("words") ?: obj.optJSONArray("displayWords") ?: continue
                    if (s > 0 && a > 0 && wordsArr.length() > 0) {
                        val list = ArrayList<String>(wordsArr.length())
                        for (w in 0 until wordsArr.length()) {
                            list.add(wordsArr.optString(w, ""))
                        }
                        result[s to a] = list
                    }
                }
            } else {
                val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyMap()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val parts = key.split(":")
                    if (parts.size != 2) continue
                    val s = parts[0].toIntOrNull() ?: continue
                    val a = parts[1].toIntOrNull() ?: continue
                    val wordsArr = obj.optJSONArray(key) ?: continue
                    if (wordsArr.length() > 0) {
                        val list = ArrayList<String>(wordsArr.length())
                        for (w in 0 until wordsArr.length()) {
                            list.add(wordsArr.optString(w, ""))
                        }
                        result[s to a] = list
                    }
                }
            }
            return result
        }
    }
}
