package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class HadithCategory(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val hadeethsCount: Int,
    val parentId: String? = null
) {
    val isRoot: Boolean
        get() = parentId.isNullOrBlank()

    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) titleId.ifBlank { titleEn } else titleEn
}

data class HadithSummary(
    val id: String,
    val title: String,
    val isOfflineCached: Boolean,
    val attribution: String = "",
    val grade: String = ""
)

data class HadithPageResult(
    val items: List<HadithSummary>,
    val currentPage: Int,
    val lastPage: Int,
    val hasMore: Boolean
)

data class HadithWordMeaning(
    val word: String,
    val meaning: String
)

data class HadithDetail(
    val id: String,
    val title: String,
    val arabicText: String,
    val translationText: String,
    val attribution: String,
    val grade: String,
    val explanation: String,
    val hints: List<String>,
    val wordsMeanings: List<HadithWordMeaning>,
    val languageCode: String
) {
    val sourceUrl: String
        get() = "https://hadeethenc.com/$languageCode/browse/hadith/$id"
}

/**
 * Repository for IslamHouse's HadeethEnc.com API with bundled offline starter hadiths,
 * cached subcategories (`categories/list`), paginated category browsing, and persistent
 * on-device caching of every viewed hadith.
 * Never edits or re-words authentic Arabic text or translations.
 */
class HadithRepository(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val starterMutex = Mutex()
    private val bookmarksMutex = Mutex()

    private val bookmarksFile: File
        get() = File(context.filesDir, "hadith_bookmarks.json")

    @Volatile
    private var starterCategories: List<HadithCategory>? = null
    @Volatile
    private var starterHadiths: List<StarterHadithRecord>? = null
    @Volatile
    private var bookmarksLoaded: Boolean = false

    private val _bookmarkedIds = MutableStateFlow<Set<String>>(emptySet())
    val bookmarkedIds: StateFlow<Set<String>> = _bookmarkedIds.asStateFlow()

    private fun ensureCacheDir(): File = File(context.filesDir, "hadith_cache").apply {
        if (!exists()) mkdirs()
    }

    private fun sanitizeKey(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64).ifBlank { "default" }

    private fun writeTextAtomically(target: File, text: String) {
        target.parentFile?.let { if (!it.exists()) it.mkdirs() }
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

    suspend fun ensureBookmarksLoaded() {
        if (bookmarksLoaded) return
        bookmarksMutex.withLock {
            if (bookmarksLoaded) return
            val loaded = withContext(Dispatchers.IO) { loadBookmarksFromDisk() }
            _bookmarkedIds.value = loaded
            bookmarksLoaded = true
        }
    }

    private data class StarterHadithRecord(
        val id: String,
        val categoryIds: List<String>,
        val arabicText: String,
        val titleEn: String,
        val hadeethEn: String,
        val explanationEn: String,
        val attributionEn: String,
        val gradeEn: String,
        val hintsEn: List<String>,
        val titleId: String,
        val hadeethId: String,
        val explanationId: String,
        val attributionId: String,
        val gradeId: String,
        val hintsId: List<String>,
        val wordsMeanings: List<HadithWordMeaning>
    ) {
        fun localizedAttribution(language: AppLanguage): String =
            if (language == AppLanguage.INDONESIAN) attributionId.ifBlank { attributionEn } else attributionEn

        fun localizedGrade(language: AppLanguage): String =
            if (language == AppLanguage.INDONESIAN) gradeId.ifBlank { gradeEn } else gradeEn

        fun toDetail(language: AppLanguage): HadithDetail {
            val isId = language == AppLanguage.INDONESIAN
            return HadithDetail(
                id = id,
                title = if (isId) titleId.ifBlank { titleEn } else titleEn,
                arabicText = arabicText,
                translationText = if (isId) hadeethId.ifBlank { hadeethEn } else hadeethEn,
                attribution = localizedAttribution(language),
                grade = localizedGrade(language),
                explanation = if (isId) explanationId.ifBlank { explanationEn } else explanationEn,
                hints = if (isId) hintsId.ifEmpty { hintsEn } else hintsEn,
                wordsMeanings = wordsMeanings,
                languageCode = if (isId) "id" else "en"
            )
        }
    }

    private suspend fun ensureStarterLoaded() {
        ensureBookmarksLoaded()
        if (starterCategories != null && starterHadiths != null) return
        starterMutex.withLock {
            if (starterCategories != null && starterHadiths != null) return
            withContext(Dispatchers.IO) {
                val raw = context.assets.open("hadith_starter.json").bufferedReader().use { it.readText() }
                val root = JSONObject(raw)

                val cats = mutableListOf<HadithCategory>()
                val catArr = root.optJSONArray("categories") ?: JSONArray()
                for (i in 0 until catArr.length()) {
                    val o = catArr.getJSONObject(i)
                    cats.add(
                        HadithCategory(
                            id = o.getString("id"),
                            titleEn = o.optString("titleEn"),
                            titleId = o.optString("titleId"),
                            hadeethsCount = o.optInt("hadeethsCount", 0),
                            parentId = normalizeParentId(o.opt("parentId"))
                        )
                    )
                }

                val hadiths = mutableListOf<StarterHadithRecord>()
                val hArr = root.optJSONArray("hadiths") ?: JSONArray()
                for (i in 0 until hArr.length()) {
                    val o = hArr.getJSONObject(i)
                    val cIds = mutableListOf<String>()
                    o.optJSONArray("categoryIds")?.let { a ->
                        for (j in 0 until a.length()) cIds.add(a.getString(j))
                    }
                    val hintsEn = mutableListOf<String>()
                    o.optJSONArray("hintsEn")?.let { a ->
                        for (j in 0 until a.length()) hintsEn.add(a.getString(j))
                    }
                    val hintsId = mutableListOf<String>()
                    o.optJSONArray("hintsId")?.let { a ->
                        for (j in 0 until a.length()) hintsId.add(a.getString(j))
                    }
                    val wm = mutableListOf<HadithWordMeaning>()
                    o.optJSONArray("wordsMeanings")?.let { a ->
                        for (j in 0 until a.length()) {
                            val w = a.getJSONObject(j)
                            wm.add(HadithWordMeaning(w.optString("word"), w.optString("meaning")))
                        }
                    }
                    hadiths.add(
                        StarterHadithRecord(
                            id = o.getString("id"),
                            categoryIds = cIds,
                            arabicText = o.optString("arabicText"),
                            titleEn = o.optString("titleEn"),
                            hadeethEn = o.optString("hadeethEn"),
                            explanationEn = o.optString("explanationEn"),
                            attributionEn = o.optString("attributionEn"),
                            gradeEn = o.optString("gradeEn"),
                            hintsEn = hintsEn,
                            titleId = o.optString("titleId"),
                            hadeethId = o.optString("hadeethId"),
                            explanationId = o.optString("explanationId"),
                            attributionId = o.optString("attributionId"),
                            gradeId = o.optString("gradeId"),
                            hintsId = hintsId,
                            wordsMeanings = wm
                        )
                    )
                }

                starterCategories = cats
                starterHadiths = hadiths
            }
        }
    }

    suspend fun getCategories(): List<HadithCategory> {
        ensureStarterLoaded()
        return starterCategories.orEmpty()
    }

    /**
     * Fetches the full HadeethEnc category tree (root categories + subcategories with `parent_id`)
     * from `categories/list/?language=...` and caches it locally per language for offline browsing.
     */
    suspend fun getAllCategoriesWithSubcategories(language: AppLanguage): List<HadithCategory> =
        withContext(Dispatchers.IO) {
            ensureStarterLoaded()
            val langParam = if (language == AppLanguage.INDONESIAN) "id" else "en"
            val cacheFile = File(ensureCacheDir(), "categories_${langParam}.json")
            val starterById = starterCategories.orEmpty().associateBy { it.id }

            val networkParsed = runCatching {
                val url = "$BASE_URL/categories/list/?language=$langParam"
                val req = Request.Builder().url(url).header("User-Agent", "IkhfaAndroid/1.2").build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body?.string().orEmpty()
                    val parsed = parseCategoriesListJson(body, language, starterById)
                    if (parsed.isNotEmpty()) {
                        runCatching { writeTextAtomically(cacheFile, body) }
                    }
                    parsed
                }
            }.getOrNull()

            if (!networkParsed.isNullOrEmpty()) return@withContext networkParsed

            if (cacheFile.exists()) {
                val cached = runCatching {
                    parseCategoriesListJson(cacheFile.readText(), language, starterById)
                }.getOrNull()
                if (!cached.isNullOrEmpty()) return@withContext cached
            }

            starterCategories.orEmpty()
        }

    suspend fun getStarterHadiths(language: AppLanguage): List<HadithSummary> {
        ensureStarterLoaded()
        return starterHadiths.orEmpty().map { rec ->
            HadithSummary(
                id = rec.id,
                title = if (language == AppLanguage.INDONESIAN) rec.titleId.ifBlank { rec.titleEn } else rec.titleEn,
                isOfflineCached = true,
                attribution = rec.localizedAttribution(language),
                grade = rec.localizedGrade(language)
            )
        }
    }

    /**
     * Every bookmarked hadith, whatever its category, resolved without network access.
     * Entries with no local content keep a blank title unless a cached list page knows it.
     */
    suspend fun getSavedHadiths(language: AppLanguage): List<HadithSummary> = withContext(Dispatchers.IO) {
        ensureStarterLoaded()
        val ids = _bookmarkedIds.value
        if (ids.isEmpty()) return@withContext emptyList()
        val langParam = if (language == AppLanguage.INDONESIAN) "id" else "en"
        val starterById = getStarterHadiths(language).associateBy { it.id }
        val listedById by lazy { cachedListSummaries(language, langParam) }

        ids.map { id ->
            starterById[id]
                ?: cachedDetailSummary(id, langParam)
                ?: listedById[id]
                ?: HadithSummary(id = id, title = "", isOfflineCached = false)
        }
    }

    private fun cachedDetailSummary(id: String, langParam: String): HadithSummary? {
        val file = File(ensureCacheDir(), "detail_${sanitizeKey(id)}_${langParam}.json")
        if (!file.exists()) return null
        val detail = runCatching { parseDetailJson(file.readText(), langParam) }.getOrNull() ?: return null
        return HadithSummary(
            id = id,
            title = detail.title,
            isOfflineCached = true,
            attribution = detail.attribution,
            grade = detail.grade
        )
    }

    private fun cachedListSummaries(language: AppLanguage, langParam: String): Map<String, HadithSummary> =
        ensureCacheDir().listFiles { file ->
            file.name.startsWith("list_") && file.name.contains("_${langParam}_p")
        }.orEmpty().flatMap { file ->
            runCatching {
                parseListPageWithLocalMetadata(file.readText(), language, langParam, 1).items
            }.getOrDefault(emptyList())
        }.associateBy { it.id }

    /**
     * Returns all bundled starter hadiths plus any locally cached HadeethEnc details
     * for instant offline unified search.
     */
    suspend fun getAllLocalHadiths(language: AppLanguage): List<HadithDetail> = withContext(Dispatchers.IO) {
        ensureStarterLoaded()
        val langParam = if (language == AppLanguage.INDONESIAN) "id" else "en"
        val byId = LinkedHashMap<String, HadithDetail>()
        starterHadiths.orEmpty().forEach { rec ->
            byId[rec.id] = rec.toDetail(language)
        }
        ensureCacheDir().listFiles { file ->
            file.name.startsWith("detail_") && file.name.endsWith("_$langParam.json")
        }?.forEach { file ->
            runCatching { parseDetailJson(file.readText(), langParam) }.getOrNull()?.let { detail ->
                if (detail.id.isNotBlank()) byId.putIfAbsent(detail.id, detail)
            }
        }
        byId.values.toList()
    }

    suspend fun getCategoryHadiths(
        categoryId: String,
        language: AppLanguage,
        page: Int = 1
    ): Result<List<HadithSummary>> = getCategoryHadithsPage(categoryId, language, page).map { it.items }

    suspend fun getCategoryHadithsPage(
        categoryId: String,
        language: AppLanguage,
        page: Int = 1
    ): Result<HadithPageResult> = withContext(Dispatchers.IO) {
        ensureStarterLoaded()
        val safePage = page.coerceAtLeast(1)
        val langParam = if (language == AppLanguage.INDONESIAN) "id" else "en"
        val safeCatId = sanitizeKey(categoryId)
        val cacheFile = File(ensureCacheDir(), "list_${safeCatId}_${langParam}_p${safePage}.json")

        val networkResult = runCatching {
            val url = "$BASE_URL/hadeeths/list/?language=$langParam&category_id=$safeCatId&page=$safePage&per_page=$PAGE_SIZE"
            val req = Request.Builder().url(url).header("User-Agent", "IkhfaAndroid/1.2").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val parsed = parseListPageWithLocalMetadata(body, language, langParam, safePage)
                if (parsed.items.isNotEmpty()) {
                    runCatching { writeTextAtomically(cacheFile, body) }
                }
                parsed
            }
        }

        if (networkResult.isSuccess) return@withContext networkResult

        // Fallback to cached page if available
        if (cacheFile.exists()) {
            val cached = runCatching {
                parseListPageWithLocalMetadata(cacheFile.readText(), language, langParam, safePage)
            }
            if (cached.isSuccess) return@withContext cached
        }

        // Starter hadiths only stand in for the starter list; under any other category they would be mislabelled
        if (safePage == 1 && categoryId == CATEGORY_STARTER) {
            val starterFallback = getStarterHadiths(language)
            if (starterFallback.isNotEmpty()) {
                return@withContext Result.success(
                    HadithPageResult(
                        items = starterFallback,
                        currentPage = 1,
                        lastPage = 1,
                        hasMore = false
                    )
                )
            }
        }
        networkResult
    }

    suspend fun getHadithDetail(
        id: String,
        language: AppLanguage
    ): Result<HadithDetail> = withContext(Dispatchers.IO) {
        ensureStarterLoaded()
        val langParam = if (language == AppLanguage.INDONESIAN) "id" else "en"

        // 1. Check bundled starter pack first (instant offline)
        starterHadiths?.firstOrNull { it.id == id }?.let { rec ->
            return@withContext Result.success(rec.toDetail(language))
        }

        // 2. Check on-device cache
        val safeId = sanitizeKey(id)
        val cacheFile = File(ensureCacheDir(), "detail_${safeId}_${langParam}.json")
        if (cacheFile.exists()) {
            val cached = runCatching { parseDetailJson(cacheFile.readText(), langParam) }
            if (cached.isSuccess) return@withContext cached
        }

        // 3. Fetch live from HadeethEnc.com API, validate JSON, then cache locally
        runCatching {
            val url = "$BASE_URL/hadeeths/one/?language=$langParam&id=$safeId"
            val req = Request.Builder().url(url).header("User-Agent", "IkhfaAndroid/1.2").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val detail = parseDetailJson(body, langParam)
                if (detail.arabicText.isBlank() && detail.translationText.isBlank()) {
                    error("Empty hadith response")
                }
                runCatching { writeTextAtomically(cacheFile, body) }
                detail
            }
        }
    }

    suspend fun toggleBookmark(hadithId: String) {
        ensureBookmarksLoaded()
        bookmarksMutex.withLock {
            withContext(Dispatchers.IO) {
                val current = _bookmarkedIds.value.toMutableSet()
                if (!current.add(hadithId)) {
                    current.remove(hadithId)
                }
                _bookmarkedIds.value = current
                runCatching {
                    val arr = JSONArray()
                    current.forEach { arr.put(it) }
                    writeTextAtomically(bookmarksFile, arr.toString())
                }
            }
        }
    }

    private fun loadBookmarksFromDisk(): Set<String> = runCatching {
        if (!bookmarksFile.exists()) return emptySet()
        val arr = JSONArray(bookmarksFile.readText())
        buildSet {
            for (i in 0 until arr.length()) add(arr.getString(i))
        }
    }.getOrDefault(emptySet())

    private fun parseListPageWithLocalMetadata(
        raw: String,
        language: AppLanguage,
        langParam: String,
        requestedPage: Int
    ): HadithPageResult {
        val starterById = starterHadiths.orEmpty().associateBy { it.id }
        val cacheDir = ensureCacheDir()
        return parseListPageJson(
            raw = raw,
            requestedPage = requestedPage,
            localMetadataProvider = { hid ->
                val starter = starterById[hid]
                if (starter != null) {
                    LocalHadithMetadata(
                        isOfflineCached = true,
                        attribution = starter.localizedAttribution(language),
                        grade = starter.localizedGrade(language)
                    )
                } else {
                    val detailFile = File(cacheDir, "detail_${sanitizeKey(hid)}_${langParam}.json")
                    if (detailFile.exists()) {
                        val parsedDetail = runCatching { parseDetailJson(detailFile.readText(), langParam) }.getOrNull()
                        LocalHadithMetadata(
                            isOfflineCached = true,
                            attribution = parsedDetail?.attribution.orEmpty(),
                            grade = parsedDetail?.grade.orEmpty()
                        )
                    } else {
                        LocalHadithMetadata(isOfflineCached = false)
                    }
                }
            }
        )
    }

    private fun parseDetailJson(raw: String, langParam: String): HadithDetail {
        val o = JSONObject(raw)
        val hints = mutableListOf<String>()
        o.optJSONArray("hints")?.let { arr ->
            for (i in 0 until arr.length()) {
                val h = arr.optString(i).trim()
                if (h.isNotEmpty()) hints.add(h)
            }
        }
        val words = mutableListOf<HadithWordMeaning>()
        o.optJSONArray("words_meanings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val w = arr.optJSONObject(i) ?: continue
                words.add(HadithWordMeaning(w.optString("word"), w.optString("meaning")))
            }
        }
        return HadithDetail(
            id = o.optString("id"),
            title = o.optString("title"),
            arabicText = o.optString("hadeeth_ar"),
            translationText = o.optString("hadeeth"),
            attribution = o.optString("attribution"),
            grade = o.optString("grade"),
            explanation = o.optString("explanation"),
            hints = hints,
            wordsMeanings = words,
            languageCode = langParam
        )
    }

    internal data class LocalHadithMetadata(
        val isOfflineCached: Boolean,
        val attribution: String = "",
        val grade: String = ""
    )

    companion object {
        private const val BASE_URL = "https://hadeethenc.com/api/v1"
        const val CATEGORY_STARTER = "starter"
        const val PAGE_SIZE = 20

        internal fun normalizeParentId(rawValue: Any?): String? {
            if (rawValue == null || rawValue === JSONObject.NULL) return null
            val text = rawValue.toString().trim()
            if (text.isEmpty() || text.equals("null", ignoreCase = true) || text == "0") return null
            return text
        }

        internal fun parseCategoriesListJson(
            raw: String,
            language: AppLanguage,
            starterById: Map<String, HadithCategory> = emptyMap()
        ): List<HadithCategory> {
            val arr = JSONArray(raw)
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isEmpty()) continue
                    val title = o.optString("title").trim()
                    if (title.isEmpty()) continue
                    val count = o.optString("hadeeths_count").toIntOrNull()
                        ?: o.optInt("hadeeths_count", 0)
                    val parentId = normalizeParentId(o.opt("parent_id"))
                    val fallback = starterById[id]
                    val titleEn = if (language == AppLanguage.ENGLISH) {
                        title
                    } else {
                        fallback?.titleEn?.ifBlank { title } ?: title
                    }
                    val titleId = if (language == AppLanguage.INDONESIAN) {
                        title
                    } else {
                        fallback?.titleId?.ifBlank { title } ?: title
                    }
                    add(
                        HadithCategory(
                            id = id,
                            titleEn = titleEn,
                            titleId = titleId,
                            hadeethsCount = count,
                            parentId = parentId
                        )
                    )
                }
            }
        }

        internal fun parseListPageJson(
            raw: String,
            requestedPage: Int,
            localMetadataProvider: (String) -> LocalHadithMetadata = { LocalHadithMetadata(false) }
        ): HadithPageResult {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("data") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val hid = o.optString("id").trim()
                    if (hid.isEmpty()) continue
                    val meta = localMetadataProvider(hid)
                    add(
                        HadithSummary(
                            id = hid,
                            title = o.optString("title"),
                            isOfflineCached = meta.isOfflineCached,
                            attribution = meta.attribution.ifBlank { o.optString("attribution") },
                            grade = meta.grade.ifBlank { o.optString("grade") }
                        )
                    )
                }
            }

            val metaObj = root.optJSONObject("meta")
            val currentPage = metaObj?.optString("current_page")?.toIntOrNull()
                ?: requestedPage.coerceAtLeast(1)
            val lastPage = metaObj?.optString("last_page")?.toIntOrNull()
                ?: if (items.size >= PAGE_SIZE) currentPage + 1 else currentPage
            val hasMore = if (metaObj != null && metaObj.has("last_page")) {
                currentPage < lastPage
            } else {
                items.size >= PAGE_SIZE
            }

            return HadithPageResult(
                items = items,
                currentPage = currentPage,
                lastPage = lastPage.coerceAtLeast(currentPage),
                hasMore = hasMore
            )
        }
    }
}
