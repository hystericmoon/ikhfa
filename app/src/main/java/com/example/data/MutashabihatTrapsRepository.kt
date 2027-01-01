package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class MutashabihTrapKind(val key: String) {
    OPENING("opening"),
    ENDING("ending"),
    INTERIOR("interior");

    companion object {
        fun fromKey(key: String?): MutashabihTrapKind = when (key) {
            "opening" -> OPENING
            "ending" -> ENDING
            else -> INTERIOR
        }
    }
}

data class MutashabihTrapPair(
    val surah1: Int,
    val ayah1: Int,
    val surah2: Int,
    val ayah2: Int,
    val score: Int,
    val kind: MutashabihTrapKind,
    val diffIndices1: Set<Int>,
    val diffIndices2: Set<Int>
)

/** One interactive question: show the prompt wording, let the user pick which ayah it belongs to. */
data class MutashabihQuizItem(
    val trap: MutashabihTrapPair,
    val promptIsFirst: Boolean,
    val choicesAreFirstCorrect: Boolean
)

interface MutashabihatTrapsRepository {
    suspend fun getAllTraps(): List<MutashabihTrapPair>
    suspend fun getTrapsForSurah(surah: Int): List<MutashabihTrapPair>
    suspend fun getTrapsForAyah(surah: Int, ayah: Int): List<MutashabihTrapPair>
}

object MutashabihatTrapsParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): List<MutashabihTrapPair> {
        val root = SimpleJson.parse(json) as? Map<String, Any?> ?: return emptyList()
        val pairs = root["pairs"] as? List<Any?> ?: return emptyList()
        val out = ArrayList<MutashabihTrapPair>(pairs.size)
        for (raw in pairs) {
            val obj = raw as? Map<String, Any?> ?: continue
            val s1 = (obj["s1"] as? Number)?.toInt() ?: continue
            val a1 = (obj["a1"] as? Number)?.toInt() ?: continue
            val s2 = (obj["s2"] as? Number)?.toInt() ?: continue
            val a2 = (obj["a2"] as? Number)?.toInt() ?: continue
            val score = (obj["score"] as? Number)?.toInt() ?: 0
            val kind = MutashabihTrapKind.fromKey(obj["kind"] as? String)
            val d1 = (obj["diff1"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }?.toSet().orEmpty()
            val d2 = (obj["diff2"] as? List<Any?>)?.mapNotNull { (it as? Number)?.toInt() }?.toSet().orEmpty()
            out.add(MutashabihTrapPair(s1, a1, s2, a2, score, kind, d1, d2))
        }
        return out
    }
}

class AssetMutashabihatTrapsRepository(
    private val context: Context
) : MutashabihatTrapsRepository {

    private val mutex = Mutex()
    @Volatile
    private var cached: List<MutashabihTrapPair>? = null

    override suspend fun getAllTraps(): List<MutashabihTrapPair> {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return@withLock it }
            val loaded = withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/mutashabihat_traps.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/mutashabihat_traps.json")
                raw?.let { runCatching { MutashabihatTrapsParser.parseJson(it) }.getOrNull() }
                    ?: emptyList()
            }
            cached = loaded
            loaded
        }
    }

    override suspend fun getTrapsForSurah(surah: Int): List<MutashabihTrapPair> =
        getAllTraps().filter { it.surah1 == surah || it.surah2 == surah }

    override suspend fun getTrapsForAyah(surah: Int, ayah: Int): List<MutashabihTrapPair> =
        getAllTraps().filter {
            (it.surah1 == surah && it.ayah1 == ayah) || (it.surah2 == surah && it.ayah2 == ayah)
        }
}
