package com.example.data

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

interface LatinTransliterationRepository {
    suspend fun getSurahTransliterations(surah: Int): Map<Int, String>
    suspend fun getAyahTransliteration(surah: Int, ayah: Int): String?
}

/**
 * Serves offline ayah-by-ayah Latin transliteration for all 6,236 ayat
 * from bundled `assets/latin_transliteration.json` with lazy in-memory caching.
 */
class AssetLatinTransliterationRepository(
    private val context: Context
) : LatinTransliterationRepository {

    private val mutex = Mutex()

    @Volatile
    private var cachedBySurah: Map<Int, Map<Int, String>>? = null

    override suspend fun getSurahTransliterations(surah: Int): Map<Int, String> {
        ensureLoaded()
        return cachedBySurah?.get(surah).orEmpty()
    }

    override suspend fun getAyahTransliteration(surah: Int, ayah: Int): String? {
        return getSurahTransliterations(surah)[ayah]
    }

    private suspend fun ensureLoaded() {
        if (cachedBySurah != null) return
        mutex.withLock {
            if (cachedBySurah != null) return
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(ASSET_NAME).use { parseTransliterationStream(it) }
                }.getOrDefault(emptyMap())
            }
            cachedBySurah = parsed
        }
    }

    companion object {
        const val ASSET_NAME = "latin_transliteration.json"

        internal fun parseTransliterationStream(stream: InputStream): Map<Int, Map<Int, String>> {
            val bySurah = LinkedHashMap<Int, MutableMap<Int, String>>(114)
            JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    if (reader.nextName() == "ayat") {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            var surah = 0
                            var ayah = 0
                            var latin = ""
                            reader.beginObject()
                            while (reader.hasNext()) {
                                when (reader.nextName()) {
                                    "surah" -> surah = reader.nextInt()
                                    "ayah" -> ayah = reader.nextInt()
                                    "latin" -> {
                                        latin = if (reader.peek() == JsonToken.NULL) {
                                            reader.nextNull()
                                            ""
                                        } else {
                                            reader.nextString()
                                        }
                                    }
                                    else -> reader.skipValue()
                                }
                            }
                            reader.endObject()
                            if (surah in 1..114 && ayah >= 1 && latin.isNotBlank()) {
                                bySurah.getOrPut(surah) { LinkedHashMap() }[ayah] = latin
                            }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
            return bySurah
        }
    }
}
