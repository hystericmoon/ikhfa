package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Quantized pitch (F0), energy, and word duration contour for one Qari ayah (from Colab Job 1). */
data class QariAcousticContour(
    val pitchBins: List<Float>, // 0f = unvoiced/silence, else 0.04f..1f
    val energyBins: List<Float>, // 0f..1f
    val wordDurationsMs: List<Int>
)

interface AcousticContourRepository {
    suspend fun getContour(reciterId: String, surah: Int, ayah: Int): QariAcousticContour?
}

object AcousticContourParser {
    @Suppress("UNCHECKED_CAST")
    fun parseJson(json: String): Map<Int, QariAcousticContour> {
        val root = SimpleJson.parse(json) as? Map<String, Any?> ?: return emptyMap()
        val ayahs = root["ayahs"] as? Map<String, Any?> ?: return emptyMap()
        val out = HashMap<Int, QariAcousticContour>(ayahs.size)
        for ((k, v) in ayahs) {
            val parts = k.split(':')
            if (parts.size != 2) continue
            val s = parts[0].toIntOrNull() ?: continue
            val a = parts[1].toIntOrNull() ?: continue
            val obj = v as? Map<String, Any?> ?: continue
            val f0Raw = obj["f0"] as? List<Any?> ?: emptyList()
            val ampRaw = obj["amp"] as? List<Any?> ?: emptyList()
            val wdurRaw = obj["wdur"] as? List<Any?> ?: emptyList()
            val f0 = f0Raw.map { item ->
                val q = (item as? Number)?.toInt() ?: 0
                if (q <= 0) 0f else 0.04f + ((q - 1) / 254f).coerceIn(0f, 1f) * 0.96f
            }
            val amp = ampRaw.map { item ->
                (((item as? Number)?.toInt() ?: 0) / 255f).coerceIn(0f, 1f)
            }
            val wdur = wdurRaw.map { item -> ((item as? Number)?.toInt() ?: 0).coerceAtLeast(0) }
            out[s * 1000 + a] = QariAcousticContour(f0, amp, wdur)
        }
        return out
    }
}

class AssetAcousticContourRepository(
    private val context: Context
) : AcousticContourRepository {

    private val mutex = Mutex()
    private val cache = ConcurrentHashMap<String, Map<Int, QariAcousticContour>>()

    override suspend fun getContour(reciterId: String, surah: Int, ayah: Int): QariAcousticContour? {
        if (reciterId.isBlank()) return null
        val loaded = cache[reciterId] ?: mutex.withLock {
            cache[reciterId] ?: withContext(Dispatchers.IO) {
                val raw = PackAssetLoader.readAssetText(context, "packs/acoustic_contours/$reciterId.json.gz")
                    ?: PackAssetLoader.readAssetText(context, "packs/acoustic_contours/$reciterId.json")
                val parsed = raw?.let { runCatching { AcousticContourParser.parseJson(it) }.getOrNull() }
                    ?: emptyMap()
                cache[reciterId] = parsed
                parsed
            }
        }
        return loaded[surah * 1000 + ayah]
    }
}
