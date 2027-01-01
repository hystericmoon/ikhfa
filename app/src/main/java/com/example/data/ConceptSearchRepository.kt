package com.example.data

import android.content.Context
import com.example.align.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ConceptAyahRef(
    val surah: Int,
    val ayah: Int
)

data class ConceptHadithRef(
    val bookKey: String,
    val hadithNumber: Int
)

data class SearchConcept(
    val key: String,
    val titleEn: String,
    val titleId: String,
    val triggers: List<String>,
    val ayat: List<ConceptAyahRef>,
    val hadith: List<ConceptHadithRef> = emptyList()
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) titleId else titleEn
}

interface ConceptSearchRepository {
    suspend fun getAllConcepts(): List<SearchConcept>
    suspend fun matchQuery(query: String, maxConcepts: Int = 3): List<SearchConcept>
}

object ConceptSearchParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): List<SearchConcept> {
        val root = SimpleJson.parse(json) as? Map<String, Any?> ?: return emptyList()
        val list = root["concepts"] as? List<Any?> ?: return emptyList()
        val out = ArrayList<SearchConcept>(list.size)
        for (raw in list) {
            val obj = raw as? Map<String, Any?> ?: continue
            val key = (obj["key"] as? String).orEmpty()
            val en = (obj["en"] as? String).orEmpty()
            val id = (obj["id"] as? String).orEmpty()
            if (en.isBlank() && id.isBlank()) continue
            val triggers = (obj["triggers"] as? List<Any?>)?.mapNotNull { it as? String }.orEmpty()
            val ayat = (obj["ayat"] as? List<Any?>)?.mapNotNull { pairRaw ->
                val p = pairRaw as? List<Any?> ?: return@mapNotNull null
                if (p.size < 2) return@mapNotNull null
                val s = (p[0] as? Number)?.toInt() ?: return@mapNotNull null
                val a = (p[1] as? Number)?.toInt() ?: return@mapNotNull null
                ConceptAyahRef(s, a)
            }.orEmpty()
            val hadith = (obj["hadith"] as? List<Any?>)?.mapNotNull { pairRaw ->
                val p = pairRaw as? List<Any?> ?: return@mapNotNull null
                if (p.size < 2) return@mapNotNull null
                val bk = p[0] as? String ?: return@mapNotNull null
                val num = (p[1] as? Number)?.toInt() ?: return@mapNotNull null
                ConceptHadithRef(bk, num)
            }.orEmpty()
            out.add(SearchConcept(key.ifBlank { en.lowercase() }, en, id, triggers, ayat, hadith))
        }
        return out
    }

    /** Scores concepts against an EN, ID, or Arabic query without needing an on-device LLM. */
    fun rankConcepts(concepts: List<SearchConcept>, rawQuery: String, maxConcepts: Int = 3): List<SearchConcept> {
        val q = rawQuery.trim().lowercase()
        if (q.length < 2) return emptyList()
        val qNormAr = ArabicNormalizer.normalize(q)
        val tokens = q.split(Regex("[\\s,.;:!?]+")).filter { it.length >= 2 }
        if (tokens.isEmpty() && qNormAr.length < 2) return emptyList()

        val scored = ArrayList<Pair<Int, SearchConcept>>()
        for (concept in concepts) {
            var score = 0
            val titleEn = concept.titleEn.lowercase()
            val titleId = concept.titleId.lowercase()
            if (titleEn.contains(q) || titleId.contains(q)) score += 6
            for (trigger in concept.triggers) {
                val tLow = trigger.lowercase()
                if (tLow == q) {
                    score += 10
                } else if (q.contains(tLow) && tLow.length >= 3) {
                    score += 6
                } else if (tLow.contains(q) && q.length >= 3) {
                    score += 4
                } else {
                    for (tok in tokens) {
                        if (tok == tLow) score += 5
                        else if (tok.length >= 4 && (tLow.startsWith(tok) || tok.startsWith(tLow))) score += 2
                    }
                }
                if (qNormAr.length >= 2 && ArabicNormalizer.normalize(tLow).contains(qNormAr)) {
                    score += 6
                }
            }
            if (score > 0) scored.add(score to concept)
        }
        return scored.sortedByDescending { it.first }.take(maxConcepts).map { it.second }
    }
}

class AssetConceptSearchRepository(
    private val context: Context
) : ConceptSearchRepository {

    private val mutex = Mutex()
    @Volatile
    private var cached: List<SearchConcept>? = null

    override suspend fun getAllConcepts(): List<SearchConcept> {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return@withLock it }
            val loaded = withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/concept_search.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/concept_search.json")
                raw?.let { runCatching { ConceptSearchParser.parseJson(it) }.getOrNull() }
                    ?: emptyList()
            }
            cached = loaded
            loaded
        }
    }

    override suspend fun matchQuery(query: String, maxConcepts: Int): List<SearchConcept> =
        ConceptSearchParser.rankConcepts(getAllConcepts(), query, maxConcepts)
}
