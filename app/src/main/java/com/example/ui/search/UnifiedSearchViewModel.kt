package com.example.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.align.ArabicNormalizer
import com.example.data.AppLanguage
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.QuranRepository
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.TranslationRepository
import com.example.data.hadithbooks.HadithBooksSource
import com.example.data.hadithbooks.HadithSearchPage
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.memorization.AyahNoteEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.hadith.HadithUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class SearchScope {
    ALL,
    QURAN,
    HADITH,
    NOTES,
    TOPICS;

    val usesQuranFilters: Boolean get() = this == ALL || this == QURAN
    val usesHadithFilters: Boolean get() = this == ALL || this == HADITH
}

enum class SearchMemorizationFilter {
    ALL,
    MEMORIZED,
    LEARNING,
    WEAK_SPOTS
}

data class UnifiedSearchFilters(
    val selectedJuz: Int? = null,
    val revelationFilter: RevelationType? = null,
    val memorizationFilter: SearchMemorizationFilter = SearchMemorizationFilter.ALL,
    val hadithCollectionFilter: HadithCollectionFilter = HadithCollectionFilter.ALL,
    val hadithGradeFilter: HadithGradeFilter = HadithGradeFilter.ALL,
    val hadithOfflineOnly: Boolean = false
) {
    val activeCount: Int
        get() = (if (selectedJuz != null) 1 else 0) +
            (if (revelationFilter != null) 1 else 0) +
            (if (memorizationFilter != SearchMemorizationFilter.ALL) 1 else 0) +
            (if (hadithCollectionFilter != HadithCollectionFilter.ALL) 1 else 0) +
            (if (hadithGradeFilter != HadithGradeFilter.ALL) 1 else 0) +
            (if (hadithOfflineOnly) 1 else 0)

    val hasAnyFilter: Boolean
        get() = activeCount > 0

    /** The filters that narrow results in [scope]; the others are kept, but do nothing there. */
    fun appliedTo(scope: SearchScope): UnifiedSearchFilters {
        val none = UnifiedSearchFilters()
        val quran = if (scope.usesQuranFilters) this else none
        val hadith = if (scope.usesHadithFilters) this else none
        return UnifiedSearchFilters(
            selectedJuz = quran.selectedJuz,
            revelationFilter = quran.revelationFilter,
            memorizationFilter = quran.memorizationFilter,
            hadithCollectionFilter = hadith.hadithCollectionFilter,
            hadithGradeFilter = hadith.hadithGradeFilter,
            hadithOfflineOnly = hadith.hadithOfflineOnly
        )
    }

    /** These filters with the ones that apply in [scope] taken off. */
    fun clearedFor(scope: SearchScope): UnifiedSearchFilters {
        val none = UnifiedSearchFilters()
        val quran = if (scope.usesQuranFilters) none else this
        val hadith = if (scope.usesHadithFilters) none else this
        return UnifiedSearchFilters(
            selectedJuz = quran.selectedJuz,
            revelationFilter = quran.revelationFilter,
            memorizationFilter = quran.memorizationFilter,
            hadithCollectionFilter = hadith.hadithCollectionFilter,
            hadithGradeFilter = hadith.hadithGradeFilter,
            hadithOfflineOnly = hadith.hadithOfflineOnly
        )
    }

    val hasQuranFilters: Boolean
        get() = selectedJuz != null ||
            revelationFilter != null ||
            memorizationFilter != SearchMemorizationFilter.ALL

    val hasHadithFilters: Boolean
        get() = hadithCollectionFilter != HadithCollectionFilter.ALL ||
            hadithGradeFilter != HadithGradeFilter.ALL ||
            hadithOfflineOnly
}

data class QuranSearchHit(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val arabicText: String,
    val translationText: String?,
    val juz: Int = 1,
    /** The searched spelling, word for word, so a match can be marked on the drawn text. */
    val matchWords: List<String> = emptyList()
)

data class HadithSearchHit(
    val id: String,
    val title: String,
    val arabicSnippet: String,
    val translationSnippet: String,
    val attribution: String = "",
    val grade: String,
    val isOfflineCached: Boolean = true
)

data class NoteSearchHit(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val tag: String,
    val noteText: String
)

data class TopicVerseRef(
    val surah: Int,
    val ayah: Int
)

data class CuratedTopicCollection(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val subtitleEn: String,
    val subtitleId: String,
    val verses: List<TopicVerseRef>
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) titleId else titleEn

    fun localizedSubtitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) subtitleId else subtitleEn
}

data class UnifiedSearchUiState(
    val query: String = "",
    val scope: SearchScope = SearchScope.ALL,
    val filters: UnifiedSearchFilters = UnifiedSearchFilters(),
    val isIndexing: Boolean = true,
    val isSearching: Boolean = false,
    val quranHits: List<QuranSearchHit> = emptyList(),
    val hadithHits: List<HadithSearchHit> = emptyList(),
    val noteHits: List<NoteSearchHit> = emptyList(),
    /** First few hits from the installed Six Books, and how many there are in all. */
    val bookHits: HadithSearchPage? = null,
    /** The search that produced [bookHits], so "See all" asks for the same one. */
    val bookRequest: HadithSearchRequest? = null,
    val selectedTopicId: String? = null,
    val topicPreviewHits: List<QuranSearchHit> = emptyList(),
    val topics: List<CuratedTopicCollection> = CURATED_TOPICS
) {
    /** The filters in force in the current scope. */
    val activeFilters: UnifiedSearchFilters
        get() = filters.appliedTo(scope)

    /** A blank Notes scope lists the notes themselves, not the curated topics. */
    val showsTopics: Boolean
        get() = scope == SearchScope.TOPICS ||
            (scope != SearchScope.NOTES && query.isBlank() && !activeFilters.hasAnyFilter)
}

/** Process-wide normalized search text, so reopening Search doesn't redo ~6k ayat. */
private object SearchCorpusCache {
    @Volatile
    private var arabic: Map<Pair<Int, Int>, String> = emptyMap()
    private val loweredTranslations = ConcurrentHashMap<String, Map<Pair<Int, Int>, String>>()

    fun normalizedArabic(ayat: List<Ayah>): Map<Pair<Int, Int>, String> {
        arabic.takeIf { it.size == ayat.size }?.let { return it }
        return ayat.associate { a ->
            (a.surah to a.ayah) to ArabicNormalizer.normalize(a.matchWords.joinToString(" "))
        }.also { arabic = it }
    }

    fun loweredTranslations(
        cacheKey: String,
        translations: Map<Pair<Int, Int>, AyahTranslation>
    ): Map<Pair<Int, Int>, String> {
        loweredTranslations[cacheKey]?.takeIf { it.size == translations.size }?.let { return it }
        return translations.mapValues { it.value.text.lowercase() }
            .also { loweredTranslations[cacheKey] = it }
    }
}

val CURATED_TOPICS = listOf(
    CuratedTopicCollection(
        id = "protection",
        titleEn = "Protection & Tranquility",
        titleId = "Perlindungan & Ketenangan",
        subtitleEn = "Ayat al-Kursi, Al-Baqarah closing, and Al-Mu'awwidhat",
        subtitleId = "Ayat Kursi, penutup Al-Baqarah, dan Al-Mu'awwidzat",
        verses = listOf(
            TopicVerseRef(2, 255),
            TopicVerseRef(2, 285),
            TopicVerseRef(2, 286),
            TopicVerseRef(112, 1),
            TopicVerseRef(113, 1),
            TopicVerseRef(114, 1)
        )
    ),
    CuratedTopicCollection(
        id = "patience",
        titleEn = "Patience (Sabr) & Ease",
        titleId = "Kesabaran (Sabr) & Kemudahan",
        subtitleEn = "Verses of steadfastness and relief after hardship",
        subtitleId = "Ayat keteguhan hati dan kemudahan setelah kesulitan",
        verses = listOf(
            TopicVerseRef(2, 153),
            TopicVerseRef(2, 155),
            TopicVerseRef(3, 200),
            TopicVerseRef(39, 10),
            TopicVerseRef(94, 5),
            TopicVerseRef(94, 6)
        )
    ),
    CuratedTopicCollection(
        id = "gratitude",
        titleEn = "Gratitude (Shukr)",
        titleId = "Syukur & Nikmat",
        subtitleEn = "Remembering Allah's blessings and increase through thanks",
        subtitleId = "Mengingat nikmat Allah dan tambahan bagi yang bersyukur",
        verses = listOf(
            TopicVerseRef(14, 7),
            TopicVerseRef(2, 152),
            TopicVerseRef(16, 18),
            TopicVerseRef(31, 12),
            TopicVerseRef(27, 40)
        )
    ),
    CuratedTopicCollection(
        id = "prayer",
        titleEn = "Prayer (Salah) & Khushu'",
        titleId = "Shalat & Kekhusyukan",
        subtitleEn = "Establishing prayer with presence of heart",
        subtitleId = "Mendirikan shalat dengan hati yang khusyuk",
        verses = listOf(
            TopicVerseRef(23, 1),
            TopicVerseRef(23, 2),
            TopicVerseRef(29, 45),
            TopicVerseRef(20, 14),
            TopicVerseRef(2, 45)
        )
    ),
    CuratedTopicCollection(
        id = "mercy",
        titleEn = "Mercy & Forgiveness",
        titleId = "Rahmat & Ampunan",
        subtitleEn = "Never despairing of the vast mercy of Allah",
        subtitleId = "Jangan berputus asa dari luasnya rahmat Allah",
        verses = listOf(
            TopicVerseRef(39, 53),
            TopicVerseRef(7, 156),
            TopicVerseRef(4, 110),
            TopicVerseRef(3, 135),
            TopicVerseRef(25, 70)
        )
    ),
    CuratedTopicCollection(
        id = "prophets",
        titleEn = "Supplications of the Prophets",
        titleId = "Doa Para Nabi",
        subtitleEn = "Quranic prayers of Ibrahim, Musa, Ayyub, Yunus & Ya'qub",
        subtitleId = "Doa Nabi Ibrahim, Musa, Ayyub, Yunus & Ya'qub dalam Al-Qur'an",
        verses = listOf(
            TopicVerseRef(21, 87),
            TopicVerseRef(21, 83),
            TopicVerseRef(20, 25),
            TopicVerseRef(12, 86),
            TopicVerseRef(2, 127)
        )
    )
)

class UnifiedSearchViewModel(
    private val quranRepository: QuranRepository,
    private val translationRepository: TranslationRepository,
    private val hadithRepository: HadithRepository,
    private val memorizationRepository: MemorizationRepository,
    private val activeTranslationKey: String,
    private val language: AppLanguage,
    private val hadithBooks: HadithBooksSource? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(UnifiedSearchUiState())
    val uiState: StateFlow<UnifiedSearchUiState> = _uiState.asStateFlow()

    private var surahMap: Map<Int, SurahInfo> = emptyMap()
    private var allAyat: List<Ayah> = emptyList()
    private var ayatByKey: Map<Pair<Int, Int>, Ayah> = emptyMap()
    private var normalizedArabicByKey: Map<Pair<Int, Int>, String> = emptyMap()
    private var translationsByKey: Map<Pair<Int, Int>, AyahTranslation> = emptyMap()
    private var loweredTranslationsByKey: Map<Pair<Int, Int>, String> = emptyMap()
    private var localHadiths: List<HadithDetail> = emptyList()
    private var allNotes: List<AyahNoteEntity> = emptyList()
    private var memorizationByKey: Map<Pair<Int, Int>, MemorizationStatus> = emptyMap()
    private var weakSpotKeys: Set<Pair<Int, Int>> = emptySet()

    private var searchJob: Job? = null

    init {
        loadSearchCorpus()
    }

    private fun loadSearchCorpus() {
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                surahMap = quranRepository.getSurahs().associateBy { it.number }
                allAyat = quranRepository.getAllAyat()
                ayatByKey = allAyat.associateBy { it.surah to it.ayah }
                normalizedArabicByKey = SearchCorpusCache.normalizedArabic(allAyat)
                val effKey = activeTranslationKey.ifBlank {
                    language.defaultTranslationKey()
                }
                translationsByKey = translationRepository.getAllTranslationsFlat(effKey)
                    .associateBy { it.surah to it.ayah }
                // Version in the cache key: translations can be updated in place
                val meta = translationRepository.getTranslationMeta(effKey)
                loweredTranslationsByKey = SearchCorpusCache.loweredTranslations(
                    "$effKey@${meta?.version}@${meta?.lastUpdate}",
                    translationsByKey
                )
                localHadiths = hadithRepository.getAllLocalHadiths(language)
                allNotes = memorizationRepository.allNotes.first()
                memorizationByKey = runCatching { memorizationRepository.allMemorization.first() }.getOrDefault(emptyMap())
                weakSpotKeys = runCatching {
                    memorizationRepository.weakSpotAyat.first().mapTo(HashSet()) { it.surah to it.ayah }
                }.getOrDefault(emptySet())
            }
            _uiState.update { it.copy(isIndexing = false) }
            // Via searchJob, so a newer keystroke cancels this run instead of being overwritten by it
            scheduleSearch(debounceMs = 0L)
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        scheduleSearch(debounceMs = 150L)
    }

    fun onScopeSelected(scope: SearchScope) {
        _uiState.update { it.copy(scope = scope) }
        scheduleSearch(debounceMs = 0L)
    }

    fun setJuzFilter(juz: Int?) {
        _uiState.update { it.copy(filters = it.filters.copy(selectedJuz = juz)) }
        scheduleSearch(debounceMs = 0L)
    }

    fun setRevelationFilter(revelation: RevelationType?) =
        setFilters { it.copy(revelationFilter = revelation) }

    fun setMemorizationFilter(filter: SearchMemorizationFilter) =
        setFilters { it.copy(memorizationFilter = filter) }

    fun setHadithCollectionFilter(filter: HadithCollectionFilter) =
        setFilters { it.copy(hadithCollectionFilter = filter) }

    fun setHadithGradeFilter(filter: HadithGradeFilter) =
        setFilters { it.copy(hadithGradeFilter = filter) }

    private fun setFilters(change: (UnifiedSearchFilters) -> UnifiedSearchFilters) {
        _uiState.update { it.copy(filters = change(it.filters)) }
        scheduleSearch(debounceMs = 0L)
    }

    fun toggleHadithOfflineOnly() {
        _uiState.update {
            it.copy(filters = it.filters.copy(hadithOfflineOnly = !it.filters.hadithOfflineOnly))
        }
        scheduleSearch(debounceMs = 0L)
    }

    /** Takes off the filters of the current scope. */
    fun clearAllFilters() {
        _uiState.update { it.copy(filters = it.filters.clearedFor(it.scope)) }
        scheduleSearch(debounceMs = 0L)
    }

    private fun scheduleSearch(debounceMs: Long) {
        searchJob?.cancel()
        val snap = _uiState.value
        if (snap.showsTopics) {
            val filteredTopics = filterTopics(snap.query)
            _uiState.update {
                it.copy(
                    isSearching = false,
                    quranHits = emptyList(),
                    hadithHits = emptyList(),
                    noteHits = emptyList(),
                    bookHits = null,
                    bookRequest = null,
                    topics = filteredTopics
                )
            }
            return
        }
        if (snap.isIndexing) return
        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val current = _uiState.value
            runSearch(current.query, current.scope, current.activeFilters)
        }
    }

    private fun filterTopics(rawQuery: String): List<CuratedTopicCollection> {
        val trimmed = rawQuery.trim().lowercase()
        if (trimmed.isEmpty()) return CURATED_TOPICS
        return CURATED_TOPICS.filter { topic ->
            topic.titleEn.lowercase().contains(trimmed) ||
                topic.titleId.lowercase().contains(trimmed) ||
                topic.subtitleEn.lowercase().contains(trimmed) ||
                topic.subtitleId.lowercase().contains(trimmed)
        }
    }

    fun selectTopic(topicId: String?) {
        if (topicId == null || _uiState.value.selectedTopicId == topicId) {
            _uiState.update { it.copy(selectedTopicId = null, topicPreviewHits = emptyList()) }
            return
        }
        val topic = CURATED_TOPICS.firstOrNull { it.id == topicId } ?: return
        val hits = topic.verses.mapNotNull { ref ->
            val ayah = ayatByKey[ref.surah to ref.ayah] ?: return@mapNotNull null
            QuranSearchHit(
                surah = ayah.surah,
                ayah = ayah.ayah,
                surahName = surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}",
                arabicText = ayah.displayText,
                translationText = translationsByKey[ayah.surah to ayah.ayah]?.text,
                juz = ayah.juz,
                matchWords = ayah.matchWords
            )
        }
        _uiState.update { it.copy(selectedTopicId = topicId, topicPreviewHits = hits) }
    }

    private suspend fun runSearch(
        rawQuery: String,
        scope: SearchScope,
        filters: UnifiedSearchFilters
    ) {
        val trimmed = rawQuery.trim()
        val hasQuery = trimmed.isNotEmpty()
        if (!hasQuery && !filters.hasAnyFilter && scope != SearchScope.NOTES) return

        _uiState.update { it.copy(isSearching = true) }

        val (qHits, hHits, nHits) = withContext(Dispatchers.Default) {
            val lower = trimmed.lowercase()
            val normalizedArabicQuery = ArabicNormalizer.normalize(trimmed)
            val isArabicQuery = normalizedArabicQuery.isNotEmpty()

            // Refresh latest notes & memorization snapshots
            val notesSnapshot = runCatching { memorizationRepository.allNotes.first() }.getOrDefault(allNotes)
            allNotes = notesSnapshot
            memorizationByKey = runCatching { memorizationRepository.allMemorization.first() }.getOrDefault(memorizationByKey)
            weakSpotKeys = runCatching {
                memorizationRepository.weakSpotAyat.first().mapTo(HashSet()) { it.surah to it.ayah }
            }.getOrDefault(weakSpotKeys)
            ensureActive() // runCatching above also swallows cancellation

            // 1. Quran search + multi-facet filters
            val quranResults = mutableListOf<QuranSearchHit>()
            val runQuran = scope == SearchScope.QURAN ||
                (scope == SearchScope.ALL && (hasQuery || filters.hasQuranFilters || !filters.hasHadithFilters))
            if (runQuran) {
                if (hasQuery) {
                    val coordMatch = Regex("^(\\d{1,3})[:\\s](\\d{1,3})$").matchEntire(trimmed)
                    if (coordMatch != null) {
                        val s = coordMatch.groupValues[1].toIntOrNull()
                        val a = coordMatch.groupValues[2].toIntOrNull()
                        if (s != null && a != null) {
                            ayatByKey[s to a]?.let { ayah ->
                                val key = ayah.surah to ayah.ayah
                                if (matchesQuranFacets(
                                        ayah = ayah,
                                        surahInfo = surahMap[ayah.surah],
                                        status = memorizationByKey[key],
                                        isWeakSpot = key in weakSpotKeys,
                                        filters = filters
                                    )
                                ) {
                                    quranResults.add(
                                        QuranSearchHit(
                                            surah = ayah.surah,
                                            ayah = ayah.ayah,
                                            surahName = surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}",
                                            arabicText = ayah.displayText,
                                            translationText = translationsByKey[key]?.text,
                                            juz = ayah.juz,
                                            matchWords = ayah.matchWords
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                if (quranResults.size < 40) {
                    // Facet-only browsing shows one opening ayah per surah, unless a
                    // memorization filter narrows down exact ayat
                    val candidates = if (!hasQuery && filters.memorizationFilter == SearchMemorizationFilter.ALL) {
                        facetBrowseAyat(allAyat, filters.selectedJuz)
                    } else {
                        allAyat
                    }
                    for (ayah in candidates) {
                        ensureActive()
                        if (quranResults.size >= 40) break
                        val key = ayah.surah to ayah.ayah
                        val surahInfo = surahMap[ayah.surah]
                        if (!matchesQuranFacets(
                                ayah = ayah,
                                surahInfo = surahInfo,
                                status = memorizationByKey[key],
                                isWeakSpot = key in weakSpotKeys,
                                filters = filters
                            )
                        ) continue

                        val trans = translationsByKey[key]
                        val matchesText = if (!hasQuery) {
                            true
                        } else {
                            val arabicMatch = isArabicQuery &&
                                normalizedArabicByKey[key]?.contains(normalizedArabicQuery) == true
                            val transMatch = !isArabicQuery && loweredTranslationsByKey[key]?.contains(lower) == true
                            val surahNameMatch = !isArabicQuery && trimmed.length >= 3 &&
                                surahInfo?.transliteration?.lowercase()?.contains(lower) == true &&
                                ayah.ayah == 1
                            arabicMatch || transMatch || surahNameMatch
                        }

                        if (matchesText) {
                            if (quranResults.none { it.surah == ayah.surah && it.ayah == ayah.ayah }) {
                                quranResults.add(
                                    QuranSearchHit(
                                        surah = ayah.surah,
                                        ayah = ayah.ayah,
                                        surahName = surahInfo?.transliteration ?: "Surah ${ayah.surah}",
                                        arabicText = ayah.displayText,
                                        translationText = trans?.text,
                                        juz = ayah.juz,
                                        matchWords = ayah.matchWords
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hadith search + Collection / Grade / Offline facets
            val hadithResults = mutableListOf<HadithSearchHit>()
            val runHadith = scope == SearchScope.HADITH ||
                (scope == SearchScope.ALL && (hasQuery || filters.hasHadithFilters || !filters.hasQuranFilters))
            if (runHadith) {
                for (h in localHadiths) {
                    ensureActive()
                    if (hadithResults.size >= 25) break
                    if (!matchesHadithFacets(
                            attribution = h.attribution,
                            grade = h.grade,
                            isOfflineCached = true,
                            filters = filters
                        )
                    ) continue

                    val matchesText = if (!hasQuery) {
                        true
                    } else {
                        val matchAr = isArabicQuery &&
                            ArabicNormalizer.normalize(h.arabicText).contains(normalizedArabicQuery)
                        val matchLat = !isArabicQuery && (
                            h.title.lowercase().contains(lower) ||
                                h.translationText.lowercase().contains(lower) ||
                                h.explanation.lowercase().contains(lower) ||
                                h.attribution.lowercase().contains(lower)
                            )
                        matchAr || matchLat
                    }
                    if (matchesText) {
                        hadithResults.add(
                            HadithSearchHit(
                                id = h.id,
                                title = h.title,
                                arabicSnippet = h.arabicText.take(140),
                                translationSnippet = h.translationText.take(180),
                                attribution = h.attribution,
                                grade = h.grade,
                                isOfflineCached = true
                            )
                        )
                    }
                }
            }

            // 3. Personal Mnemonic & Tadabbur Notes search
            val noteResults = mutableListOf<NoteSearchHit>()
            val runNotes = scope == SearchScope.NOTES || (scope == SearchScope.ALL && hasQuery)
            if (runNotes) {
                for (n in notesSnapshot) {
                    ensureActive()
                    // Cap search matches only; a blank query is browsing all notes
                    if (hasQuery && noteResults.size >= 20) break
                    val ayahObj = ayatByKey[n.surah to n.ayah]
                    val surahInfo = surahMap[n.surah]
                    if (filters.selectedJuz != null && ayahObj?.juz != filters.selectedJuz) continue
                    if (filters.revelationFilter != null && surahInfo?.revelationType != filters.revelationFilter) continue
                    val matchesNote = !hasQuery ||
                        n.noteText.lowercase().contains(lower) ||
                        n.tag.lowercase().contains(lower)
                    if (matchesNote) {
                        noteResults.add(
                            NoteSearchHit(
                                surah = n.surah,
                                ayah = n.ayah,
                                surahName = surahInfo?.transliteration ?: "Surah ${n.surah}",
                                tag = n.tag,
                                noteText = n.noteText
                            )
                        )
                    }
                }
            }

            Triple(quranResults, hadithResults, noteResults)
        }

        val bookRequest = bookRequest(trimmed, scope, filters)
        val bookHits = bookRequest
            ?.let { hadithBooks?.search(it, limit = BOOK_HITS_SHOWN) }
            ?.takeIf { it.total > 0 }

        _uiState.update {
            it.copy(
                isSearching = false,
                bookHits = bookHits,
                bookRequest = bookRequest,
                quranHits = qHits,
                hadithHits = hHits,
                noteHits = nHits,
                topics = filterTopics(trimmed)
            )
        }
    }

    private fun bookRequest(
        query: String,
        scope: SearchScope,
        filters: UnifiedSearchFilters
    ): HadithSearchRequest? {
        if (hadithBooks == null || !scope.usesHadithFilters) return null
        // "2:255" asks for a verse.
        if (query.isEmpty() || (scope == SearchScope.ALL && ':' in query)) return null
        val collection = when (filters.hadithCollectionFilter) {
            HadithCollectionFilter.BUKHARI -> setOf("bukhari")
            HadithCollectionFilter.MUSLIM -> setOf("muslim")
            else -> null
        }
        val grade = when (filters.hadithGradeFilter) {
            HadithGradeFilter.SAHIH -> "sahih"
            HadithGradeFilter.HASAN -> "hasan"
            else -> null
        }
        return HadithSearchRequest(query = query, bookKeys = collection, gradeWord = grade)
    }

    companion object {
        const val BOOK_HITS_SHOWN = 5

        /** Ayat shown when browsing by facets: the first of each surah, within [juz] if given. */
        fun facetBrowseAyat(ayat: List<Ayah>, juz: Int?): List<Ayah> =
            if (juz == null) {
                ayat.filter { it.ayah == 1 }
            } else {
                ayat.filter { it.juz == juz }.distinctBy { it.surah }
            }

        fun matchesQuranFacets(
            ayah: Ayah,
            surahInfo: SurahInfo?,
            status: MemorizationStatus?,
            isWeakSpot: Boolean,
            filters: UnifiedSearchFilters
        ): Boolean {
            if (filters.selectedJuz != null && ayah.juz != filters.selectedJuz) return false
            if (filters.revelationFilter != null && surahInfo?.revelationType != filters.revelationFilter) {
                return false
            }
            return when (filters.memorizationFilter) {
                SearchMemorizationFilter.ALL -> true
                SearchMemorizationFilter.MEMORIZED -> status == MemorizationStatus.MEMORIZED
                SearchMemorizationFilter.LEARNING -> status == MemorizationStatus.MEMORIZING
                SearchMemorizationFilter.WEAK_SPOTS -> isWeakSpot
            }
        }

        fun matchesHadithFacets(
            attribution: String,
            grade: String,
            isOfflineCached: Boolean,
            filters: UnifiedSearchFilters
        ): Boolean {
            if (filters.hadithOfflineOnly && !isOfflineCached) return false
            if (!HadithUiState.matchesCollectionFilter(attribution, filters.hadithCollectionFilter)) {
                return false
            }
            if (!HadithUiState.matchesGradeFilter(grade, filters.hadithGradeFilter)) {
                return false
            }
            return true
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val translationRepository: TranslationRepository,
        private val hadithRepository: HadithRepository,
        private val memorizationRepository: MemorizationRepository,
        private val activeTranslationKey: String,
        private val language: AppLanguage,
        private val hadithBooks: HadithBooksSource? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UnifiedSearchViewModel(
                quranRepository = quranRepository,
                translationRepository = translationRepository,
                hadithRepository = hadithRepository,
                memorizationRepository = memorizationRepository,
                activeTranslationKey = activeTranslationKey,
                language = language,
                hadithBooks = hadithBooks
            ) as T
        }
    }
}
