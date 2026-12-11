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

interface QuranRepository {
    suspend fun getSurahs(): List<SurahInfo>
    suspend fun getJuzs(): List<JuzInfo>
    suspend fun getSurah(surahNumber: Int): SurahInfo?
    suspend fun getAyatForSurah(surahNumber: Int): List<Ayah>
    suspend fun getAllAyat(): List<Ayah> = emptyList()
    suspend fun getPageStarts(): List<MushafPageStart> = emptyList()
    suspend fun getPageNumberForAyah(surah: Int, ayah: Int): Int = 1
    suspend fun getMushafPage(pageNumber: Int): MushafPageContent? = null
}

/**
 * Loads unmodified Tanzil Quran metadata, 604-page Madani page boundaries,
 * and ayat from bundled JSON assets using streaming [JsonReader].
 */
class AssetQuranRepository(
    private val context: Context
) : QuranRepository {

    private val metadataMutex = Mutex()
    private val ayatMutex = Mutex()
    private val pagesMutex = Mutex()

    @Volatile
    private var cachedSurahs: List<SurahInfo>? = null

    @Volatile
    private var cachedJuzs: List<JuzInfo>? = null

    @Volatile
    private var cachedAyatBySurah: Map<Int, List<Ayah>>? = null

    @Volatile
    private var cachedAllAyat: List<Ayah>? = null

    @Volatile
    private var cachedPageStarts: List<MushafPageStart>? = null

    @Volatile
    private var cachedHizbQuarters: List<HizbQuarterStart>? = null

    override suspend fun getSurahs(): List<SurahInfo> {
        ensureMetadataLoaded()
        return cachedSurahs.orEmpty()
    }

    override suspend fun getJuzs(): List<JuzInfo> {
        ensureMetadataLoaded()
        return cachedJuzs.orEmpty()
    }

    override suspend fun getSurah(surahNumber: Int): SurahInfo? {
        return getSurahs().firstOrNull { it.number == surahNumber }
    }

    override suspend fun getAyatForSurah(surahNumber: Int): List<Ayah> {
        ensureAyatLoaded()
        return cachedAyatBySurah?.get(surahNumber).orEmpty()
    }

    override suspend fun getAllAyat(): List<Ayah> {
        ensureAyatLoaded()
        return cachedAllAyat.orEmpty()
    }

    override suspend fun getPageStarts(): List<MushafPageStart> {
        ensurePagesLoaded()
        return cachedPageStarts.orEmpty()
    }

    override suspend fun getPageNumberForAyah(surah: Int, ayah: Int): Int {
        val starts = getPageStarts()
        if (starts.isEmpty()) return 1
        var low = 0
        var high = starts.size - 1
        var best = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            val cmp = comparePosition(starts[mid].surah, starts[mid].ayah, surah, ayah)
            if (cmp <= 0) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return starts[best].page
    }

    override suspend fun getMushafPage(pageNumber: Int): MushafPageContent? {
        val starts = getPageStarts()
        if (starts.isEmpty()) return null
        val clamped = pageNumber.coerceIn(1, starts.size)
        val start = starts[clamped - 1]
        val nextStart = starts.getOrNull(clamped)
        val all = getAllAyat()
        if (all.isEmpty()) return null

        val startIdx = lowerBoundAyah(all, start.surah, start.ayah)
        val endIdx = if (nextStart == null) {
            all.size
        } else {
            lowerBoundAyah(all, nextStart.surah, nextStart.ayah)
        }
        val pageAyat = if (startIdx < endIdx) all.subList(startIdx, endIdx).toList() else emptyList()

        val firstAyah = pageAyat.firstOrNull()
        val juz = firstAyah?.juz ?: 1
        val hizb = findHizbForPosition(firstAyah?.surah ?: start.surah, firstAyah?.ayah ?: start.ayah)
        return MushafPageContent(
            pageNumber = clamped,
            juz = juz,
            hizb = hizb,
            ayat = pageAyat
        )
    }

    private fun lowerBoundAyah(all: List<Ayah>, surah: Int, ayah: Int): Int {
        var low = 0
        var high = all.size
        while (low < high) {
            val mid = (low + high) ushr 1
            val item = all[mid]
            if (comparePosition(item.surah, item.ayah, surah, ayah) < 0) {
                low = mid + 1
            } else {
                high = mid
            }
        }
        return low
    }

    private suspend fun findHizbForPosition(surah: Int, ayah: Int): Int {
        ensurePagesLoaded()
        val quarters = cachedHizbQuarters.orEmpty()
        if (quarters.isEmpty()) return 1
        var low = 0
        var high = quarters.size - 1
        var best = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            val cmp = comparePosition(quarters[mid].surah, quarters[mid].ayah, surah, ayah)
            if (cmp <= 0) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return ((quarters[best].quarter - 1) / 4) + 1
    }

    private fun comparePosition(s1: Int, a1: Int, s2: Int, a2: Int): Int {
        return if (s1 != s2) s1.compareTo(s2) else a1.compareTo(a2)
    }

    private suspend fun ensureMetadataLoaded() {
        if (cachedSurahs != null && cachedJuzs != null) return
        metadataMutex.withLock {
            if (cachedSurahs != null && cachedJuzs != null) return
            val (surahs, juzs) = withContext(Dispatchers.IO) {
                context.assets.open(METADATA_ASSET).use { stream ->
                    parseMetadataStream(stream)
                }
            }
            cachedSurahs = surahs
            cachedJuzs = juzs
        }
    }

    private suspend fun ensureAyatLoaded() {
        if (cachedAyatBySurah != null && cachedAllAyat != null) return
        ayatMutex.withLock {
            if (cachedAyatBySurah != null && cachedAllAyat != null) return
            val grouped = withContext(Dispatchers.IO) {
                context.assets.open(AYAT_ASSET).use { stream ->
                    parseAyatStream(stream)
                }
            }
            cachedAyatBySurah = grouped
            cachedAllAyat = grouped.values.flatten()
        }
    }

    private suspend fun ensurePagesLoaded() {
        if (cachedPageStarts != null && cachedHizbQuarters != null) return
        pagesMutex.withLock {
            if (cachedPageStarts != null && cachedHizbQuarters != null) return
            val (pages, quarters) = withContext(Dispatchers.IO) {
                context.assets.open(PAGES_ASSET).use { stream ->
                    parsePagesStream(stream)
                }
            }
            cachedPageStarts = pages
            cachedHizbQuarters = quarters
        }
    }

    companion object {
        const val METADATA_ASSET = "quran_metadata.json"
        const val AYAT_ASSET = "quran_ayat.json"
        const val PAGES_ASSET = "quran_pages.json"

        internal fun parsePagesStream(
            stream: InputStream
        ): Pair<List<MushafPageStart>, List<HizbQuarterStart>> {
            val pages = mutableListOf<MushafPageStart>()
            val quarters = mutableListOf<HizbQuarterStart>()
            JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "pages" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var p = 1
                                var s = 1
                                var a = 1
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "page" -> p = reader.nextInt()
                                        "sura" -> s = reader.nextInt()
                                        "aya" -> a = reader.nextInt()
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()
                                pages.add(MushafPageStart(page = p, surah = s, ayah = a))
                            }
                            reader.endArray()
                        }
                        "hizbQuarters" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var q = 1
                                var s = 1
                                var a = 1
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "quarter" -> q = reader.nextInt()
                                        "sura" -> s = reader.nextInt()
                                        "aya" -> a = reader.nextInt()
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()
                                quarters.add(HizbQuarterStart(quarter = q, surah = s, ayah = a))
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
            return pages to quarters
        }

        internal fun parseMetadataStream(stream: InputStream): Pair<List<SurahInfo>, List<JuzInfo>> {
            val surahs = mutableListOf<SurahInfo>()
            val juzs = mutableListOf<JuzInfo>()
            JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "surahs" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                surahs.add(readSurah(reader))
                            }
                            reader.endArray()
                        }
                        "juzs" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                juzs.add(readJuz(reader))
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
            return surahs to juzs
        }

        internal fun parseAyatStream(stream: InputStream): Map<Int, List<Ayah>> {
            val grouped = LinkedHashMap<Int, MutableList<Ayah>>(114)
            JsonReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    val ayah = readAyah(reader)
                    grouped.getOrPut(ayah.surah) { mutableListOf() }.add(ayah)
                }
                reader.endArray()
            }
            return grouped
        }

        private fun readSurah(reader: JsonReader): SurahInfo {
            var number = 0
            var arabicName = ""
            var transliteration = ""
            var englishName = ""
            var indonesianName = ""
            var ayahCount = 0
            var revelationType = RevelationType.MECCAN
            var bismillah: String? = null
            val juzNumbers = mutableListOf<Int>()
            val juzStartAyahs = LinkedHashMap<Int, Int>()

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "number" -> number = reader.nextInt()
                    "arabicName" -> arabicName = reader.nextString()
                    "transliteration" -> transliteration = reader.nextString()
                    "englishName" -> englishName = reader.nextString()
                    "indonesianName" -> indonesianName = reader.nextString()
                    "ayahCount" -> ayahCount = reader.nextInt()
                    "revelationType" -> {
                        val raw = reader.nextString()
                        revelationType = if (raw.equals("Medinan", ignoreCase = true)) {
                            RevelationType.MEDINAN
                        } else {
                            RevelationType.MECCAN
                        }
                    }
                    "bismillah" -> {
                        if (reader.peek() == JsonToken.NULL) {
                            reader.nextNull()
                            bismillah = null
                        } else {
                            bismillah = reader.nextString()
                        }
                    }
                    "juzNumbers" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            juzNumbers.add(reader.nextInt())
                        }
                        reader.endArray()
                    }
                    "juzStartAyahs" -> {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val juzKey = reader.nextName().toInt()
                            val startAyah = reader.nextInt()
                            juzStartAyahs[juzKey] = startAyah
                        }
                        reader.endObject()
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            return SurahInfo(
                number = number,
                arabicName = arabicName,
                transliteration = transliteration,
                englishName = englishName,
                indonesianName = indonesianName,
                ayahCount = ayahCount,
                revelationType = revelationType,
                bismillah = bismillah,
                juzNumbers = juzNumbers,
                juzStartAyahs = juzStartAyahs
            )
        }

        private fun readJuz(reader: JsonReader): JuzInfo {
            var number = 0
            var startSurah = 1
            var startAyah = 1
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "number" -> number = reader.nextInt()
                    "startSurah" -> startSurah = reader.nextInt()
                    "startAyah" -> startAyah = reader.nextInt()
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            return JuzInfo(number = number, startSurah = startSurah, startAyah = startAyah)
        }

        private fun readAyah(reader: JsonReader): Ayah {
            var surah = 0
            var ayah = 0
            var juz = 1
            val displayWords = mutableListOf<String>()
            val matchWords = mutableListOf<String>()

            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "surah" -> surah = reader.nextInt()
                    "ayah" -> ayah = reader.nextInt()
                    "juz" -> juz = reader.nextInt()
                    "displayWords" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            displayWords.add(reader.nextString())
                        }
                        reader.endArray()
                    }
                    "matchWords" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            matchWords.add(reader.nextString())
                        }
                        reader.endArray()
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            return Ayah(
                surah = surah,
                ayah = ayah,
                juz = juz,
                displayWords = displayWords,
                matchWords = matchWords
            )
        }
    }
}
