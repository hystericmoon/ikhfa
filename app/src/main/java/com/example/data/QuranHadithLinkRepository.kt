package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Pointer-only cross-link to a Six Books hadith (ZERO hadith text stored in git/assets). */
data class QuranHadithLink(
    val bookKey: String,
    val hadithNumber: Int,
    val score: Int
) {
    val ref: String get() = "$bookKey:$hadithNumber"
}

interface QuranHadithLinkRepository {
    suspend fun getLinksForAyah(surah: Int, ayah: Int): List<QuranHadithLink>
}

object QuranHadithLinkParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): Map<Int, List<QuranHadithLink>> {
        val root = SimpleJson.parse(json) as? Map<String, Any?> ?: return emptyMap()
        val linksObj = root["links"] as? Map<String, Any?> ?: return emptyMap()
        val out = HashMap<Int, List<QuranHadithLink>>(linksObj.size)
        for ((k, v) in linksObj) {
            val parts = k.split(':')
            if (parts.size != 2) continue
            val s = parts[0].toIntOrNull() ?: continue
            val a = parts[1].toIntOrNull() ?: continue
            val list = v as? List<Any?> ?: continue
            val refs = list.mapNotNull { entryRaw ->
                val arr = entryRaw as? List<Any?> ?: return@mapNotNull null
                if (arr.size < 2) return@mapNotNull null
                val book = arr[0] as? String ?: return@mapNotNull null
                val hnum = (arr[1] as? Number)?.toInt() ?: return@mapNotNull null
                val sc = (arr.getOrNull(2) as? Number)?.toInt() ?: 80
                QuranHadithLink(book, hnum, sc)
            }
            if (refs.isNotEmpty()) out[s * 1000 + a] = refs
        }
        return out
    }
}

class AssetQuranHadithLinkRepository(
    private val context: Context
) : QuranHadithLinkRepository {

    private val mutex = Mutex()
    @Volatile
    private var cached: Map<Int, List<QuranHadithLink>>? = null

    override suspend fun getLinksForAyah(surah: Int, ayah: Int): List<QuranHadithLink> {
        val map = cached ?: mutex.withLock {
            cached ?: withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/quran_hadith_links.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/quran_hadith_links.json")
                val parsed = raw?.let { runCatching { QuranHadithLinkParser.parseJson(it) }.getOrNull() }
                    ?: emptyMap()
                cached = parsed
                parsed
            }
        }
        return map[surah * 1000 + ayah].orEmpty()
    }
}
