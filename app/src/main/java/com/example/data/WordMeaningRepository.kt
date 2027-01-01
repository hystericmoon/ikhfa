package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Word-by-word gloss and 3-letter Arabic root loaded from the Colab pack `word_meanings_roots.json.gz`. */
data class WordMeaningEntry(
    val meaningEn: String?,
    val meaningId: String?,
    val root: String?
) {
    fun localizedMeaning(language: AppLanguage): String? =
        if (language == AppLanguage.INDONESIAN) meaningId ?: meaningEn else meaningEn ?: meaningId
}

data class RootFamilyHit(
    val surah: Int,
    val ayah: Int,
    val wordIndex: Int
)

interface WordMeaningRepository {
    suspend fun isAvailable(): Boolean
    suspend fun getWordMeaning(surah: Int, ayah: Int, wordIndex: Int): WordMeaningEntry?
    suspend fun getAyahMeanings(surah: Int, ayah: Int): List<WordMeaningEntry>?
    suspend fun getRootFamily(root: String, maxHits: Int = 20): List<RootFamilyHit>
}

class ParsedWordMeanings(
    private val roots: List<String>,
    private val en: List<String>,
    private val id: List<String>,
    private val ayahs: Map<Int, IntArray>, // packed triples: [enIdx, idIdx, rootIdx, ...]
    private val rootIndex: Map<String, List<RootFamilyHit>>
) {
    val isEmpty: Boolean get() = ayahs.isEmpty()

    fun getAyahMeanings(surah: Int, ayah: Int): List<WordMeaningEntry>? {
        val packed = ayahs[surah * 1000 + ayah] ?: return null
        val wc = packed.size / 3
        return List(wc) { idx ->
            val enI = packed[idx * 3]
            val idI = packed[idx * 3 + 1]
            val rtI = packed[idx * 3 + 2]
            WordMeaningEntry(
                meaningEn = en.getOrNull(enI),
                meaningId = id.getOrNull(idI),
                root = roots.getOrNull(rtI)
            )
        }
    }

    fun getWordMeaning(surah: Int, ayah: Int, wordIndex: Int): WordMeaningEntry? {
        val packed = ayahs[surah * 1000 + ayah] ?: return null
        val base = wordIndex * 3
        if (base < 0 || base + 2 >= packed.size) return null
        return WordMeaningEntry(
            meaningEn = en.getOrNull(packed[base]),
            meaningId = id.getOrNull(packed[base + 1]),
            root = roots.getOrNull(packed[base + 2])
        )
    }

    fun getRootFamily(root: String, maxHits: Int = 20): List<RootFamilyHit> =
        rootIndex[root]?.take(maxHits).orEmpty()
}

object WordMeaningParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): ParsedWordMeanings {
        val root = SimpleJson.parse(json) as? Map<String, Any?>
            ?: return ParsedWordMeanings(emptyList(), emptyList(), emptyList(), emptyMap(), emptyMap())
        val roots = (root["roots"] as? List<Any?>)?.map { (it as? String).orEmpty() }.orEmpty()
        val en = (root["en"] as? List<Any?>)?.map { (it as? String).orEmpty() }.orEmpty()
        val id = (root["id"] as? List<Any?>)?.map { (it as? String).orEmpty() }.orEmpty()
        val ayahsRaw = root["ayahs"] as? Map<String, Any?> ?: emptyMap()

        val packedByAyah = HashMap<Int, IntArray>(ayahsRaw.size)
        val rootIdx = HashMap<String, MutableList<RootFamilyHit>>()

        for ((key, value) in ayahsRaw) {
            val parts = key.split(':')
            if (parts.size != 2) continue
            val s = parts[0].toIntOrNull() ?: continue
            val a = parts[1].toIntOrNull() ?: continue
            val words = value as? List<Any?> ?: continue
            val packed = IntArray(words.size * 3) { -1 }
            for (wi in words.indices) {
                val triple = words[wi] as? List<Any?> ?: continue
                val enI = (triple.getOrNull(0) as? Number)?.toInt() ?: -1
                val idI = (triple.getOrNull(1) as? Number)?.toInt() ?: -1
                val rtI = (triple.getOrNull(2) as? Number)?.toInt() ?: -1
                packed[wi * 3] = enI
                packed[wi * 3 + 1] = idI
                packed[wi * 3 + 2] = rtI
                if (rtI in roots.indices) {
                    val rStr = roots[rtI]
                    if (rStr.isNotEmpty()) {
                        val list = rootIdx.getOrPut(rStr) { ArrayList() }
                        if (list.size < 40) list.add(RootFamilyHit(s, a, wi))
                    }
                }
            }
            packedByAyah[s * 1000 + a] = packed
        }
        return ParsedWordMeanings(roots, en, id, packedByAyah, rootIdx)
    }
}

class AssetWordMeaningRepository(
    private val context: Context
) : WordMeaningRepository {

    private val mutex = Mutex()
    @Volatile
    private var cached: ParsedWordMeanings? = null

    private suspend fun ensureLoaded(): ParsedWordMeanings {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return@withLock it }
            val parsed = withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/word_meanings_roots.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/word_meanings_roots.json")
                raw?.let { runCatching { WordMeaningParser.parseJson(it) }.getOrNull() }
                    ?: ParsedWordMeanings(emptyList(), emptyList(), emptyList(), emptyMap(), emptyMap())
            }
            cached = parsed
            parsed
        }
    }

    override suspend fun isAvailable(): Boolean = !ensureLoaded().isEmpty
    override suspend fun getWordMeaning(surah: Int, ayah: Int, wordIndex: Int): WordMeaningEntry? =
        ensureLoaded().getWordMeaning(surah, ayah, wordIndex)
    override suspend fun getAyahMeanings(surah: Int, ayah: Int): List<WordMeaningEntry>? =
        ensureLoaded().getAyahMeanings(surah, ayah)
    override suspend fun getRootFamily(root: String, maxHits: Int): List<RootFamilyHit> =
        ensureLoaded().getRootFamily(root, maxHits)
}
