package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.JsonReader
import android.util.JsonToken
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

private const val TAG = "TranslationRepo"
private const val WEEKLY_INTERVAL_MS = 7L * 24L * 60L * 60L * 1000L

interface TranslationRepository {
    suspend fun getAvailableTranslations(): List<TranslationMeta>
    suspend fun getTranslationMeta(key: String): TranslationMeta?
    suspend fun getSurahTranslations(key: String, surah: Int): Map<Int, AyahTranslation>
    suspend fun getAyahTranslation(key: String, surah: Int, ayah: Int): AyahTranslation?
    suspend fun getAllTranslationsFlat(key: String): List<AyahTranslation> = emptyList()
    suspend fun checkAndUpdateTranslation(key: String): TranslationUpdateResult
    suspend fun maybeRunWeeklyWifiUpdate(
        activeKey: String,
        lastCheckedMillis: Long,
        onChecked: suspend (Long) -> Unit
    )
}

/**
 * Serves unmodified QuranEnc.com translations offline from bundled assets,
 * transparently overlaying any newer versions downloaded into app-private storage.
 */
class QuranEncTranslationRepository(
    private val context: Context,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) : TranslationRepository {

    private val mutex = Mutex()
    private val loadedBundles = mutableMapOf<String, LoadedBundle>()
    private var cachedIndex: List<TranslationMeta>? = null

    private data class LoadedBundle(
        val meta: TranslationMeta,
        val bySurah: Map<Int, Map<Int, AyahTranslation>>
    )

    private fun overrideFile(key: String): File {
        val dir = File(context.filesDir, "translations")
        if (!dir.exists()) dir.mkdirs()
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        return File(dir, "$safeKey.json")
    }

    override suspend fun getAvailableTranslations(): List<TranslationMeta> = mutex.withLock {
        val baseIndex = cachedIndex ?: withContext(Dispatchers.IO) {
            context.assets.open("translations/translations_index.json").use { parseIndex(it) }
        }.also { cachedIndex = it }

        // Merge metadata from any locally updated override files
        baseIndex.map { baseMeta ->
            val loaded = loadedBundles[baseMeta.key]
            if (loaded != null) {
                loaded.meta
            } else {
                val file = overrideFile(baseMeta.key)
                if (file.exists()) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            FileInputStream(file).use { readMetaOnly(it) }
                        }.getOrNull() ?: baseMeta
                    }
                } else {
                    baseMeta
                }
            }
        }
    }

    override suspend fun getTranslationMeta(key: String): TranslationMeta? {
        if (key.isBlank()) return null
        return getAvailableTranslations().firstOrNull { it.key == key }
    }

    override suspend fun getSurahTranslations(key: String, surah: Int): Map<Int, AyahTranslation> {
        if (key.isBlank()) return emptyMap()
        val bundle = ensureLoaded(key)
        val fromBundle = bundle?.bySurah?.get(surah)
        if (!fromBundle.isNullOrEmpty()) return fromBundle
        if (key == TranslationKeys.INDONESIAN_KEMENAG && surah in 1..114) {
            return fetchOrLoadKemenagSurahFallback(surah)
        }
        return emptyMap()
    }

    override suspend fun getAyahTranslation(key: String, surah: Int, ayah: Int): AyahTranslation? {
        if (key.isBlank()) return null
        return getSurahTranslations(key, surah)[ayah]
    }

    override suspend fun getAllTranslationsFlat(key: String): List<AyahTranslation> {
        if (key.isBlank()) return emptyList()
        val bundle = ensureLoaded(key) ?: return emptyList()
        return bundle.bySurah.values.flatMap { it.values }
    }

    override suspend fun checkAndUpdateTranslation(key: String): TranslationUpdateResult {
        if (key.isBlank()) return TranslationUpdateResult.Failed("No translation selected")
        val currentMeta = getTranslationMeta(key)
            ?: return TranslationUpdateResult.Failed("Unknown translation key: $key")

        if (key == TranslationKeys.INDONESIAN_KEMENAG) {
            return withContext(Dispatchers.IO) {
                try {
                    val verifyJson = httpGet("https://equran.id/api/v2/surat/1")
                    val parsed = parseEquranSurahTranslations(verifyJson, 1)
                    if (parsed.isEmpty()) {
                        TranslationUpdateResult.Failed("Unexpected response from EQuran.id")
                    } else {
                        TranslationUpdateResult.UpToDate(currentMeta.version)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Kemenag RI translation check failed", e)
                    TranslationUpdateResult.Failed(e.localizedMessage ?: "Network error")
                }
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val listUrl = "https://quranenc.com/api/v1/translations/list/${currentMeta.language}"
                val listJsonStr = httpGet(listUrl)
                val listRoot = JSONObject(listJsonStr)
                val arr = listRoot.getJSONArray("translations")

                var remoteObj: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    if (item.optString("key") == key) {
                        remoteObj = item
                        break
                    }
                }
                if (remoteObj == null) {
                    return@withContext TranslationUpdateResult.Failed("Translation not found on QuranEnc.com")
                }

                val remoteVersion = remoteObj.optString("version", currentMeta.version)
                val remoteLastUpdate = remoteObj.optLong("last_update", currentMeta.lastUpdate)

                if (!isNewerVersion(currentMeta.version, remoteVersion) &&
                    remoteLastUpdate <= currentMeta.lastUpdate
                ) {
                    return@withContext TranslationUpdateResult.UpToDate(currentMeta.version)
                }

                // Download all 114 surahs unmodified from QuranEnc API
                val ayatArray = JSONArray()
                for (surahNum in 1..114) {
                    val surahUrl = "https://quranenc.com/api/v1/translation/sura/$key/$surahNum"
                    val surahJson = JSONObject(httpGet(surahUrl))
                    val rows = surahJson.getJSONArray("result")
                    for (j in 0 until rows.length()) {
                        val row = rows.getJSONObject(j)
                        ayatArray.put(
                            JSONObject().apply {
                                put("surah", row.getString("sura").toInt())
                                put("ayah", row.getString("aya").toInt())
                                put("text", row.optString("translation", ""))
                                put("footnotes", row.optString("footnotes", ""))
                            }
                        )
                    }
                }

                if (ayatArray.length() < 6236) {
                    return@withContext TranslationUpdateResult.Failed(
                        "Incomplete translation download (${ayatArray.length()}/6236 ayat)"
                    )
                }

                val updatedMetaObj = JSONObject().apply {
                    put("key", key)
                    put("language", currentMeta.language)
                    put("title", remoteObj.optString("title", currentMeta.title))
                    put("publisher", currentMeta.publisher)
                    put("version", remoteVersion)
                    put("lastUpdate", remoteLastUpdate)
                    put("description", remoteObj.optString("description", currentMeta.description))
                    put("source", "QuranEnc.com")
                    put("ayatCount", ayatArray.length())
                }

                val bundleJson = JSONObject().apply {
                    put("meta", updatedMetaObj)
                    put("ayat", ayatArray)
                }

                val target = overrideFile(key)
                val temp = File(target.parentFile, "${target.name}.tmp")
                try {
                    temp.writeText(bundleJson.toString(), StandardCharsets.UTF_8)
                    if (!temp.renameTo(target)) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                    }
                } catch (e: Exception) {
                    runCatching { temp.delete() }
                    throw e
                }

                mutex.withLock {
                    loadedBundles.remove(key)
                }

                TranslationUpdateResult.Updated(
                    oldVersion = currentMeta.version,
                    newVersion = remoteVersion
                )
            } catch (e: Exception) {
                Log.e(TAG, "Translation update check failed for $key", e)
                TranslationUpdateResult.Failed(e.localizedMessage ?: "Network error")
            }
        }
    }

    override suspend fun maybeRunWeeklyWifiUpdate(
        activeKey: String,
        lastCheckedMillis: Long,
        onChecked: suspend (Long) -> Unit
    ) {
        if (activeKey.isBlank()) return
        val now = System.currentTimeMillis()
        if (now - lastCheckedMillis < WEEKLY_INTERVAL_MS) return
        if (!isOnWifi()) return

        onChecked(now)
        runCatching { checkAndUpdateTranslation(activeKey) }
    }

    private fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun httpGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "IkhfaApp/1.0")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            return resp.body?.string() ?: throw IllegalStateException("Empty body")
        }
    }

    private suspend fun ensureLoaded(key: String): LoadedBundle? {
        mutex.withLock {
            loadedBundles[key]?.let { return it }
        }
        val parsed = withContext(Dispatchers.IO) {
            val override = overrideFile(key)
            val stream: InputStream = if (override.exists()) {
                FileInputStream(override)
            } else {
                try {
                    context.assets.open("translations/$key.json")
                } catch (e: Exception) {
                    Log.e(TAG, "Translation asset not found for key=$key", e)
                    return@withContext null
                }
            }
            stream.use { parseBundle(it) }
        } ?: return null

        mutex.withLock {
            loadedBundles[key] = parsed
        }
        return parsed
    }

    private fun kemenagFallbackCacheFile(surah: Int): File {
        val dir = File(context.filesDir, "translations/kemenag_cache")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "surah_$surah.json")
    }

    private suspend fun fetchOrLoadKemenagSurahFallback(surah: Int): Map<Int, AyahTranslation> {
        return withContext(Dispatchers.IO) {
            val cacheFile = kemenagFallbackCacheFile(surah)
            if (cacheFile.exists()) {
                val cached = runCatching {
                    parseEquranSurahTranslations(cacheFile.readText(StandardCharsets.UTF_8), surah)
                }.getOrNull()
                if (!cached.isNullOrEmpty()) return@withContext cached
            }
            runCatching {
                val raw = httpGet("https://equran.id/api/v2/surat/$surah")
                val parsed = parseEquranSurahTranslations(raw, surah)
                if (parsed.isNotEmpty()) {
                    val tmp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
                    try {
                        tmp.writeText(raw, StandardCharsets.UTF_8)
                        if (!tmp.renameTo(cacheFile)) {
                            tmp.copyTo(cacheFile, overwrite = true)
                            tmp.delete()
                        }
                    } catch (_: Exception) {
                        runCatching { tmp.delete() }
                    }
                }
                parsed
            }.getOrDefault(emptyMap())
        }
    }

    private fun parseIndex(stream: InputStream): List<TranslationMeta> {
        val result = mutableListOf<TranslationMeta>()
        JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "translations") {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        result.add(readMetaObject(reader))
                    }
                    reader.endArray()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }
        return result
    }

    private fun readMetaOnly(stream: InputStream): TranslationMeta? {
        JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "meta") {
                    return readMetaObject(reader)
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }
        return null
    }

    private fun parseBundle(stream: InputStream): LoadedBundle {
        var meta: TranslationMeta? = null
        val bySurah = LinkedHashMap<Int, MutableMap<Int, AyahTranslation>>(114)

        JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "meta" -> meta = readMetaObject(reader)
                    "ayat" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            val t = readAyahTranslation(reader)
                            bySurah.getOrPut(t.surah) { LinkedHashMap() }[t.ayah] = t
                        }
                        reader.endArray()
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }

        return LoadedBundle(
            meta = meta ?: TranslationMeta("", "en", "", "", "", 0L, ""),
            bySurah = bySurah
        )
    }

    private fun readMetaObject(reader: JsonReader): TranslationMeta {
        var key = ""
        var language = "en"
        var title = ""
        var publisher = ""
        var version = ""
        var lastUpdate = 0L
        var description = ""
        var source = "QuranEnc.com"

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "key" -> key = nextStringOrEmpty(reader)
                "language" -> language = nextStringOrEmpty(reader)
                "title" -> title = nextStringOrEmpty(reader)
                "publisher" -> publisher = nextStringOrEmpty(reader)
                "version" -> version = nextStringOrEmpty(reader)
                "lastUpdate" -> lastUpdate = if (reader.peek() == JsonToken.NULL) {
                    reader.nextNull(); 0L
                } else {
                    reader.nextLong()
                }
                "description" -> description = nextStringOrEmpty(reader)
                "source" -> source = nextStringOrEmpty(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return TranslationMeta(
            key = key,
            language = language,
            title = title,
            publisher = publisher,
            version = version,
            lastUpdate = lastUpdate,
            description = description,
            source = source
        )
    }

    private fun readAyahTranslation(reader: JsonReader): AyahTranslation {
        var surah = 0
        var ayah = 0
        var text = ""
        var footnotes = ""

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "surah" -> surah = reader.nextInt()
                "ayah" -> ayah = reader.nextInt()
                "text" -> text = nextStringOrEmpty(reader)
                "footnotes" -> footnotes = nextStringOrEmpty(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        return AyahTranslation(surah = surah, ayah = ayah, text = text, footnotes = footnotes)
    }

    private fun nextStringOrEmpty(reader: JsonReader): String {
        return if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            ""
        } else {
            reader.nextString()
        }
    }

    companion object {
        internal fun parseEquranSurahTranslations(rawJson: String, surah: Int): Map<Int, AyahTranslation> {
            val result = LinkedHashMap<Int, AyahTranslation>()
            val root = JSONObject(rawJson)
            val data = root.optJSONObject("data") ?: return result
            val ayat = data.optJSONArray("ayat") ?: return result
            for (i in 0 until ayat.length()) {
                val item = ayat.optJSONObject(i) ?: continue
                val ayahNum = item.optInt("nomorAyat", 0)
                val text = item.optString("teksIndonesia", "").trim()
                if (ayahNum > 0 && text.isNotEmpty()) {
                    result[ayahNum] = AyahTranslation(
                        surah = surah,
                        ayah = ayahNum,
                        text = text,
                        footnotes = ""
                    )
                }
            }
            return result
        }

        internal fun isNewerVersion(current: String, remote: String): Boolean {
            val cParts = current.split(".").mapNotNull { it.toIntOrNull() }
            val rParts = remote.split(".").mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(cParts.size, rParts.size)
            for (i in 0 until maxLen) {
                val c = cParts.getOrElse(i) { 0 }
                val r = rParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }
    }
}
