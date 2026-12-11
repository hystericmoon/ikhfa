package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class TafsirSource(
    val id: String,
    val displayTitle: String,
    val attribution: String,
    val languageCode: String,
    val isRtl: Boolean
) {
    IBN_KATHIR_EN(
        id = "ibn_kathir_en",
        displayTitle = "Ibn Kathir (EN)",
        attribution = "Tafsir Ibn Kathir (Abridged) · Open Tafsir API",
        languageCode = "en",
        isRtl = false
    ),
    KEMENAG_ID(
        id = "kemenag_id",
        displayTitle = "Kemenag (ID)",
        attribution = "Tafsir Tahlili Kemenag RI · EQuran.id",
        languageCode = "id",
        isRtl = false
    ),
    SAADI_AR(
        id = "saadi_ar",
        displayTitle = "تفسير السعدي",
        attribution = "تفسير تيسير الكريم الرحمن — الشيخ عبد الرحمن السعدي",
        languageCode = "ar",
        isRtl = true
    );

    companion object {
        fun defaultFor(language: AppLanguage): TafsirSource = when (language) {
            AppLanguage.INDONESIAN -> KEMENAG_ID
            AppLanguage.ENGLISH -> IBN_KATHIR_EN
        }
    }
}

data class TafsirEntry(
    val surah: Int,
    val ayah: Int,
    val source: TafsirSource,
    val text: String,
    val fromCache: Boolean
)

/**
 * Fetches classical & ministry-approved Quran Tafsir per ayah with persistent on-device caching.
 */
class TafsirRepository(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private fun ensureCacheDir(): File = File(context.filesDir, "tafsir_cache").apply {
        if (!exists()) mkdirs()
    }

    private fun writeTextAtomically(target: File, text: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        try {
            tmp.writeText(text)
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            runCatching { tmp.delete() }
            throw e
        }
    }

    suspend fun getTafsir(
        surah: Int,
        ayah: Int,
        source: TafsirSource
    ): Result<TafsirEntry> = withContext(Dispatchers.IO) {
        when (source) {
            TafsirSource.KEMENAG_ID -> fetchKemenagTafsir(surah, ayah)
            TafsirSource.IBN_KATHIR_EN -> fetchSpa5kTafsir(surah, ayah, source, "en-tafisr-ibn-kathir")
            TafsirSource.SAADI_AR -> fetchSpa5kTafsir(surah, ayah, source, "ar-tafseer-al-saddi")
        }
    }

    private fun fetchSpa5kTafsir(
        surah: Int,
        ayah: Int,
        source: TafsirSource,
        slug: String
    ): Result<TafsirEntry> {
        val cacheFile = File(ensureCacheDir(), "${source.id}_${surah}_$ayah.json")
        if (cacheFile.exists()) {
            val cached = runCatching {
                val text = JSONObject(cacheFile.readText()).optString("text").trim()
                if (text.isNotEmpty()) TafsirEntry(surah, ayah, source, text, fromCache = true) else null
            }.getOrNull()
            if (cached != null) return Result.success(cached)
        }

        return runCatching {
            val url = "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$surah/$ayah.json"
            val req = Request.Builder().url(url).header("User-Agent", "IkhfaAndroid/1.2").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val text = JSONObject(body).optString("text").trim()
                if (text.isEmpty()) error("Empty tafsir response")
                runCatching { writeTextAtomically(cacheFile, body) }
                TafsirEntry(surah, ayah, source, text, fromCache = false)
            }
        }
    }

    private fun fetchKemenagTafsir(surah: Int, ayah: Int): Result<TafsirEntry> {
        val cacheFile = File(ensureCacheDir(), "kemenag_surah_$surah.json")
        if (cacheFile.exists()) {
            val cached = runCatching {
                extractKemenagAyah(cacheFile.readText(), surah, ayah, fromCache = true)
            }.getOrNull()
            if (cached != null) return Result.success(cached)
        }

        return runCatching {
            val url = "https://equran.id/api/v2/tafsir/$surah"
            val req = Request.Builder().url(url).header("User-Agent", "IkhfaAndroid/1.2").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val entry = extractKemenagAyah(body, surah, ayah, fromCache = false)
                    ?: error("Tafsir not found for $surah:$ayah")
                runCatching { writeTextAtomically(cacheFile, body) }
                entry
            }
        }
    }

    private fun extractKemenagAyah(
        raw: String,
        surah: Int,
        ayah: Int,
        fromCache: Boolean
    ): TafsirEntry? {
        val data = JSONObject(raw).optJSONObject("data") ?: return null
        val arr = data.optJSONArray("tafsir") ?: return null
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optInt("ayat") == ayah) {
                val text = item.optString("teks").trim()
                if (text.isNotEmpty()) {
                    return TafsirEntry(surah, ayah, TafsirSource.KEMENAG_ID, text, fromCache)
                }
            }
        }
        return null
    }
}
