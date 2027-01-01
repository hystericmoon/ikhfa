package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SurahSection(
    val startAyah: Int,
    val endAyah: Int,
    val titleEn: String,
    val titleId: String
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) titleId else titleEn
}

interface SurahSectionRepository {
    suspend fun getSections(surah: Int): List<SurahSection>
}

object SurahSectionParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): Map<Int, List<SurahSection>> {
        val root = SimpleJson.parse(json) as? Map<String, Any?> ?: return emptyMap()
        val surahs = root["surahs"] as? Map<String, Any?> ?: return emptyMap()
        val out = HashMap<Int, List<SurahSection>>(surahs.size)
        for ((k, v) in surahs) {
            val surahNum = k.toIntOrNull() ?: continue
            val list = v as? List<Any?> ?: continue
            val secs = list.mapNotNull { item ->
                val obj = item as? Map<String, Any?> ?: return@mapNotNull null
                val start = (obj["start"] as? Number)?.toInt() ?: return@mapNotNull null
                val end = (obj["end"] as? Number)?.toInt() ?: return@mapNotNull null
                val en = (obj["en"] as? String).orEmpty()
                val id = (obj["id"] as? String).orEmpty()
                SurahSection(start, end, en, id)
            }
            if (secs.isNotEmpty()) out[surahNum] = secs
        }
        return out
    }
}

class AssetSurahSectionRepository(
    private val context: Context
) : SurahSectionRepository {

    private val mutex = Mutex()
    @Volatile
    private var cached: Map<Int, List<SurahSection>>? = null

    override suspend fun getSections(surah: Int): List<SurahSection> {
        val map = cached ?: mutex.withLock {
            cached ?: withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/surah_sections.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/surah_sections.json")
                val parsed = raw?.let { runCatching { SurahSectionParser.parseJson(it) }.getOrNull() }
                    ?: emptyMap()
                cached = parsed
                parsed
            }
        }
        return map[surah].orEmpty()
    }
}
