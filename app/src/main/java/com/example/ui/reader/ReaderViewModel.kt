package com.example.ui.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.align.AyahTextEntry
import com.example.align.MutashabihMatch
import com.example.align.WordOccurrenceIndex
import com.example.align.WordOccurrenceResult
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.LatinTransliterationRepository
import com.example.data.MadinahLineLayoutRepository
import com.example.data.MadinahPageLineMap
import com.example.data.MushafPageContent
import com.example.data.MutashabihatRepository
import com.example.data.QuranRepository
import com.example.data.ScriptStyle
import com.example.data.SurahInfo
import com.example.data.TranslationMeta
import com.example.data.TranslationRepository
import com.example.data.AyahPhraseSpan
import com.example.data.UserPreferencesRepository
import com.example.data.WordClipWindow
import com.example.data.WordTimingRepository
import com.example.memorization.AyahNoteEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.memorization.WordHeatmapEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ReaderUiState {
    data object Loading : ReaderUiState
    data class Error(val message: String?) : ReaderUiState
    data class Success(
        val surah: SurahInfo,
        val surahMap: Map<Int, SurahInfo>,
        val ayat: List<Ayah>,
        val initialAyah: Int,
        val hasPreviousSurah: Boolean,
        val hasNextSurah: Boolean,
        val translations: Map<Int, AyahTranslation>,
        val translationMeta: TranslationMeta?,
        val latinTransliterations: Map<Int, String> = emptyMap(),
        val memorizationStatuses: Map<Int, MemorizationStatus>,
        val wordHeatmaps: Map<Pair<Int, Int>, WordHeatmapEntity>,
        val similarCountsByAyah: Map<Int, Int>,
        val ayahNotes: Map<Int, AyahNoteEntity>,
        val allAyahNotes: Map<Pair<Int, Int>, AyahNoteEntity> = emptyMap(),
        val activeMushafPage: MushafPageContent?,
        val ayahPageNumbers: Map<Int, Int> = emptyMap()
    ) : ReaderUiState
}

class ReaderViewModel(
    private val surahNumber: Int,
    private val initialAyah: Int,
    private val quranRepository: QuranRepository,
    private val translationRepository: TranslationRepository,
    private val latinTransliterationRepository: LatinTransliterationRepository,
    private val memorizationRepository: MemorizationRepository,
    private val mutashabihatRepository: MutashabihatRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val madinahLineLayoutRepository: MadinahLineLayoutRepository? = null,
    private val wordTimingRepository: WordTimingRepository? = null,
    private val savedState: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val baseLoad = MutableStateFlow<BaseLoadState>(BaseLoadState.Loading)
    private val translationState = MutableStateFlow<Pair<TranslationMeta?, Map<Int, AyahTranslation>>>(
        null to emptyMap()
    )
    private val latinState = MutableStateFlow<Map<Int, String>>(emptyMap())
    private val similarCountsState = MutableStateFlow<Map<Int, Int>>(emptyMap())
    private val mushafPageState = MutableStateFlow<MushafPageContent?>(null)
    private val activeMutashabihat = MutableStateFlow<Pair<Ayah, List<MutashabihMatch>>?>(null)
    val mutashabihatSheetState: StateFlow<Pair<Ayah, List<MutashabihMatch>>?> = activeMutashabihat

    private val _wordOccurrences = MutableStateFlow<WordOccurrenceResult?>(null)
    val wordOccurrences: StateFlow<WordOccurrenceResult?> = _wordOccurrences

    private val _selectedAyah = MutableStateFlow<Int?>(savedState[KEY_SELECTED_AYAH])
    val selectedAyah: StateFlow<Int?> = _selectedAyah

    private var cachedCorpus: List<AyahTextEntry>? = null

    private val surahMemStatuses = memorizationRepository.observeSurahStatuses(surahNumber)
    private val surahWordHeatmaps = memorizationRepository.observeWordHeatmapsForSurah(surahNumber)
    private val surahNotes = memorizationRepository.observeNotesForSurah(surahNumber)
    private val allNotesFlow = memorizationRepository.allNotes

    private val metaAndPageFlow = combine(
        translationState,
        latinState,
        surahMemStatuses,
        surahWordHeatmaps,
        similarCountsState,
        surahNotes,
        allNotesFlow,
        mushafPageState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val trans = values[0] as Pair<TranslationMeta?, Map<Int, AyahTranslation>>
        @Suppress("UNCHECKED_CAST")
        val latin = values[1] as Map<Int, String>
        @Suppress("UNCHECKED_CAST")
        val mem = values[2] as Map<Int, MemorizationStatus>
        @Suppress("UNCHECKED_CAST")
        val heat = values[3] as Map<Pair<Int, Int>, WordHeatmapEntity>
        @Suppress("UNCHECKED_CAST")
        val simCounts = values[4] as Map<Int, Int>
        @Suppress("UNCHECKED_CAST")
        val notes = values[5] as Map<Int, AyahNoteEntity>
        @Suppress("UNCHECKED_CAST")
        val allNotesList = values[6] as List<AyahNoteEntity>
        val page = values[7] as MushafPageContent?
        ReaderAuxData(
            translationMeta = trans.first,
            translations = trans.second,
            latinTransliterations = latin,
            memorizationStatuses = mem,
            wordHeatmaps = heat,
            similarCountsByAyah = simCounts,
            ayahNotes = notes,
            allAyahNotes = allNotesList.associateBy { it.surah to it.ayah },
            activeMushafPage = page
        )
    }

    val uiState: StateFlow<ReaderUiState> = combine(
        baseLoad,
        metaAndPageFlow
    ) { load, aux ->
        when (load) {
            is BaseLoadState.Loading -> ReaderUiState.Loading
            is BaseLoadState.Error -> ReaderUiState.Error(load.message)
            is BaseLoadState.Loaded -> ReaderUiState.Success(
                surah = load.surah,
                surahMap = load.surahMap,
                ayat = load.ayat,
                initialAyah = load.initialAyah,
                hasPreviousSurah = surahNumber > 1,
                hasNextSurah = surahNumber < 114,
                translations = aux.translations,
                translationMeta = aux.translationMeta,
                latinTransliterations = aux.latinTransliterations,
                memorizationStatuses = aux.memorizationStatuses,
                wordHeatmaps = aux.wordHeatmaps,
                similarCountsByAyah = aux.similarCountsByAyah,
                ayahNotes = aux.ayahNotes,
                allAyahNotes = aux.allAyahNotes,
                activeMushafPage = aux.activeMushafPage,
                ayahPageNumbers = load.ayahPageNumbers
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState.Loading
    )

    private var loadedTranslationKey: String? = null
    private var mushafPageJob: Job? = null
    // Declared before init: loadSurah can run eagerly on Main.immediate and write here.
    private val mushafPageCache = java.util.concurrent.ConcurrentHashMap<Int, MushafPageContent>()

    init {
        loadSurah()
        loadLatinWhenShown()
        loadSimilarCountsWhenEnabled()
    }

    private fun loadLatinWhenShown() {
        viewModelScope.launch {
            preferencesRepository.preferences
                .map { it.showLatinTransliteration }
                .distinctUntilChanged()
                .collect { show ->
                    if (show && latinState.value.isEmpty()) {
                        runCatching {
                            latinState.value =
                                latinTransliterationRepository.getSurahTransliterations(surahNumber)
                        }
                    }
                }
        }
    }

    private fun loadSimilarCountsWhenEnabled() {
        viewModelScope.launch {
            combine(
                baseLoad.filterIsInstance<BaseLoadState.Loaded>().map { it.ayat },
                preferencesRepository.preferences.map { it.mutashabihatAlertsEnabled }
            ) { ayat, enabled -> ayat.takeIf { enabled } }
                .distinctUntilChanged()
                .collectLatest { ayat ->
                    if (ayat == null || similarCountsState.value.isNotEmpty()) return@collectLatest
                    // Whole-Quran indexing: let the first frames of the reader go first.
                    delay(SIMILAR_COUNTS_DELAY_MS)
                    runCatching {
                        similarCountsState.value = mutashabihatRepository.findSimilarCountsForSurah(
                            surah = surahNumber,
                            ayahNumbers = ayat.map { it.ayah }
                        )
                    }
                }
        }
    }

    fun loadSurah() {
        viewModelScope.launch {
            baseLoad.value = BaseLoadState.Loading
            try {
                val allSurahs = quranRepository.getSurahs()
                val surah = allSurahs.firstOrNull { it.number == surahNumber }
                    ?: throw IllegalArgumentException("Surah $surahNumber not found")
                val ayat = quranRepository.getAyatForSurah(surahNumber)
                val safeInitialAyah = initialAyah.coerceIn(1, surah.ayahCount)
                val pageNumbers = withContext(Dispatchers.Default) {
                    ayat.associate { ayah ->
                        ayah.ayah to quranRepository.getPageNumberForAyah(surahNumber, ayah.ayah)
                    }
                }
                if (savedState.get<Boolean>(KEY_SELECTED_AYAH_SET) != true) {
                    setSelectedAyah(safeInitialAyah)
                }
                baseLoad.value = BaseLoadState.Loaded(
                    surah = surah,
                    surahMap = allSurahs.associateBy { it.number },
                    ayat = ayat,
                    initialAyah = safeInitialAyah,
                    ayahPageNumbers = pageNumbers
                )

                // Load authentic Madani Mushaf page for initial ayah
                mushafPageJob?.cancel()
                mushafPageJob = viewModelScope.launch {
                    runCatching {
                        val pageNum = savedState[KEY_MUSHAF_PAGE]
                            ?: quranRepository.getPageNumberForAyah(surahNumber, safeInitialAyah)
                        val page = quranRepository.getMushafPage(pageNum)
                        if (page != null) mushafPageCache[page.pageNumber] = page
                        mushafPageState.value = page
                    }
                }
            } catch (e: Exception) {
                baseLoad.value = BaseLoadState.Error(e.localizedMessage)
            }
        }
    }

    suspend fun loadMushafPage(pageNumber: Int): MushafPageContent {
        val clamped = pageNumber.coerceIn(1, 604)
        mushafPageCache[clamped]?.let { return it }
        val loaded = quranRepository.getMushafPage(clamped)
        if (loaded != null) {
            mushafPageCache[clamped] = loaded
            return loaded
        }
        return MushafPageContent(
            pageNumber = clamped,
            juz = 1,
            hizb = 1,
            ayat = emptyList()
        )
    }

    fun peekMushafPage(pageNumber: Int): MushafPageContent? = mushafPageCache[pageNumber]

    suspend fun loadMushafPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle): MadinahPageLineMap? {
        return runCatching {
            madinahLineLayoutRepository?.getPageLineMap(pageNumber.coerceIn(1, 604), scriptStyle)
        }.getOrNull()
    }

    fun peekMushafPageLineMap(pageNumber: Int, scriptStyle: ScriptStyle): MadinahPageLineMap? =
        madinahLineLayoutRepository?.peekPageLineMap(pageNumber, scriptStyle)

    fun navigateMushafPage(pageNumber: Int) {
        // Only the latest request may land, or a slow earlier page would pull the pager back.
        mushafPageJob?.cancel()
        savedState[KEY_MUSHAF_PAGE] = pageNumber
        mushafPageJob = viewModelScope.launch {
            runCatching {
                mushafPageState.value = loadMushafPage(pageNumber)
            }
        }
    }

    /** Moves the mushaf to the page holding this ayah, for a switch from the ayah list. */
    fun showMushafPageForAyah(surah: Int, ayah: Int) {
        mushafPageJob?.cancel()
        mushafPageJob = viewModelScope.launch {
            runCatching {
                val pageNumber = quranRepository.getPageNumberForAyah(surah, ayah)
                savedState[KEY_MUSHAF_PAGE] = pageNumber
                mushafPageState.value = loadMushafPage(pageNumber)
            }
        }
    }

    fun openMutashabihatForAyah(ayah: Ayah) {
        viewModelScope.launch {
            val matches = runCatching {
                mutashabihatRepository.findSimilarForAyah(ayah.surah, ayah.ayah)
            }.getOrDefault(emptyList())
            if (matches.isNotEmpty()) {
                activeMutashabihat.value = ayah to matches
            }
        }
    }

    fun dismissMutashabihat() {
        activeMutashabihat.value = null
    }

    fun inspectWordOccurrences(ayah: Ayah, wordIndex: Int) {
        val rawWord = ayah.matchWords.getOrElse(wordIndex) {
            ayah.displayWords.getOrElse(wordIndex) { "" }
        }
        _wordOccurrences.value = null
        if (rawWord.isBlank()) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val corpus = cachedCorpus ?: quranRepository.getAllAyat().map { a ->
                    AyahTextEntry(
                        surah = a.surah,
                        ayah = a.ayah,
                        displayWords = a.displayWords,
                        matchWords = a.matchWords
                    )
                }.also { cachedCorpus = it }
                WordOccurrenceIndex.findOccurrences(
                    rawArabicWord = rawWord,
                    corpus = corpus,
                    excludeSurah = ayah.surah,
                    excludeAyah = ayah.ayah,
                    maxHits = 20
                )
            }
            _wordOccurrences.value = result
        }
    }

    fun clearWordOccurrences() {
        _wordOccurrences.value = null
    }

    fun saveAyahNote(ayahNumber: Int, noteText: String, tag: String) {
        saveAyahNoteForAyah(surahNumber, ayahNumber, noteText, tag)
    }

    fun saveAyahNoteForAyah(surah: Int, ayahNumber: Int, noteText: String, tag: String) {
        viewModelScope.launch {
            memorizationRepository.saveAyahNote(surah, ayahNumber, noteText, tag)
        }
    }

    fun deleteAyahNote(ayahNumber: Int) {
        deleteAyahNoteForAyah(surahNumber, ayahNumber)
    }

    fun deleteAyahNoteForAyah(surah: Int, ayahNumber: Int) {
        viewModelScope.launch {
            memorizationRepository.deleteAyahNote(surah, ayahNumber)
        }
    }

    suspend fun loadTranslationForAyah(
        surah: Int,
        ayahNumber: Int,
        translationKey: String
    ): Triple<TranslationMeta?, AyahTranslation?, String?> = withContext(Dispatchers.IO) {
        val meta = if (translationKey.isNotBlank()) {
            runCatching { translationRepository.getTranslationMeta(translationKey) }.getOrNull()
        } else null
        val translation = if (translationKey.isNotBlank()) {
            runCatching { translationRepository.getSurahTranslations(translationKey, surah)[ayahNumber] }.getOrNull()
        } else null
        val latin = runCatching {
            latinTransliterationRepository.getSurahTransliterations(surah)[ayahNumber]
        }.getOrNull()
        Triple(meta, translation, latin)
    }

    fun syncTranslationKey(translationKey: String) {
        if (translationKey == loadedTranslationKey) return
        loadedTranslationKey = translationKey
        if (translationKey.isBlank()) {
            translationState.value = null to emptyMap()
            return
        }
        viewModelScope.launch {
            val meta = translationRepository.getTranslationMeta(translationKey)
            val trans = translationRepository.getSurahTranslations(translationKey, surahNumber)
            translationState.value = meta to trans
        }
    }

    /** Records the "last read" position used by Resume; saved bookmarks are untouched. */
    fun saveReadingPosition(surah: Int, ayahNumber: Int) {
        viewModelScope.launch {
            preferencesRepository.saveBookmark(
                surahNumber = surah,
                ayahNumber = ayahNumber
            )
        }
    }

    fun removeSavedBookmark(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            preferencesRepository.removeSavedBookmark(surahNumber, ayahNumber)
        }
    }

    fun toggleBookmark(ayahNumber: Int, isCurrentlyBookmarked: Boolean): Boolean {
        return toggleBookmarkForAyah(surahNumber, ayahNumber, isCurrentlyBookmarked)
    }

    fun toggleBookmarkForAyah(
        targetSurah: Int,
        targetAyah: Int,
        isCurrentlyBookmarked: Boolean
    ): Boolean {
        viewModelScope.launch {
            if (isCurrentlyBookmarked) {
                preferencesRepository.removeSavedBookmark(targetSurah, targetAyah)
            } else {
                preferencesRepository.toggleSavedBookmark(targetSurah, targetAyah)
            }
        }
        return !isCurrentlyBookmarked
    }

    fun toggleSelectedAyah(ayahNumber: Int) {
        val next = if (_selectedAyah.value == ayahNumber) null else ayahNumber
        setSelectedAyah(next)
    }

    fun setSelectedAyah(ayahNumber: Int?) {
        savedState[KEY_SELECTED_AYAH_SET] = true
        savedState[KEY_SELECTED_AYAH] = ayahNumber
        _selectedAyah.value = ayahNumber
    }

    fun setAyahMemorization(ayah: Ayah, status: MemorizationStatus) {
        viewModelScope.launch {
            memorizationRepository.setAyahStatus(
                surah = ayah.surah,
                ayah = ayah.ayah,
                juz = ayah.juz,
                status = status
            )
        }
    }

    fun cycleAyahMemorization(ayah: Ayah, currentStatus: MemorizationStatus) {
        val next = when (currentStatus) {
            MemorizationStatus.NOT_STARTED -> MemorizationStatus.MEMORIZING
            MemorizationStatus.MEMORIZING -> MemorizationStatus.MEMORIZED
            MemorizationStatus.MEMORIZED -> MemorizationStatus.NOT_STARTED
        }
        viewModelScope.launch {
            memorizationRepository.setAyahStatus(
                surah = ayah.surah,
                ayah = ayah.ayah,
                juz = ayah.juz,
                status = next
            )
        }
    }

    fun setWholeSurahMemorization(status: MemorizationStatus) {
        val loaded = baseLoad.value as? BaseLoadState.Loaded ?: return
        viewModelScope.launch {
            memorizationRepository.setSurahStatus(loaded.ayat, status)
        }
    }

    fun hasWordTimings(reciterId: String): Boolean =
        wordTimingRepository?.hasTimings(reciterId) ?: false

    suspend fun loadWordTimings(reciterId: String): Boolean =
        wordTimingRepository?.loadReciter(reciterId) ?: false

    fun resolveActiveWordIndex(
        reciterId: String,
        surah: Int,
        ayah: Int,
        positionMs: Long
    ): Int? = wordTimingRepository?.findActiveWordIndex(reciterId, surah, ayah, positionMs)

    fun getWordAudioClipWindow(
        reciterId: String,
        surah: Int,
        ayah: Int,
        wordIndex: Int
    ): WordClipWindow? = wordTimingRepository?.getWordAudioClipWindow(reciterId, surah, ayah, wordIndex)

    fun getAyahPhraseSpans(
        reciterId: String,
        surah: Int,
        ayah: Int,
        displayWords: List<String>
    ): List<AyahPhraseSpan> = wordTimingRepository?.getAyahPhraseSpans(reciterId, surah, ayah, displayWords).orEmpty()

    private companion object {
        const val SIMILAR_COUNTS_DELAY_MS = 600L
        const val KEY_MUSHAF_PAGE = "mushafPage"
        const val KEY_SELECTED_AYAH = "selectedAyah"
        const val KEY_SELECTED_AYAH_SET = "selectedAyahSet"
    }

    private data class ReaderAuxData(
        val translationMeta: TranslationMeta?,
        val translations: Map<Int, AyahTranslation>,
        val latinTransliterations: Map<Int, String>,
        val memorizationStatuses: Map<Int, MemorizationStatus>,
        val wordHeatmaps: Map<Pair<Int, Int>, WordHeatmapEntity>,
        val similarCountsByAyah: Map<Int, Int>,
        val ayahNotes: Map<Int, AyahNoteEntity>,
        val allAyahNotes: Map<Pair<Int, Int>, AyahNoteEntity>,
        val activeMushafPage: MushafPageContent?
    )

    private sealed interface BaseLoadState {
        data object Loading : BaseLoadState
        data class Error(val message: String?) : BaseLoadState
        data class Loaded(
            val surah: SurahInfo,
            val surahMap: Map<Int, SurahInfo>,
            val ayat: List<Ayah>,
            val initialAyah: Int,
            val ayahPageNumbers: Map<Int, Int> = emptyMap()
        ) : BaseLoadState
    }

    class Factory(
        private val surahNumber: Int,
        private val initialAyah: Int,
        private val quranRepository: QuranRepository,
        private val translationRepository: TranslationRepository,
        private val latinTransliterationRepository: LatinTransliterationRepository,
        private val memorizationRepository: MemorizationRepository,
        private val mutashabihatRepository: MutashabihatRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val madinahLineLayoutRepository: MadinahLineLayoutRepository? = null,
        private val wordTimingRepository: WordTimingRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return ReaderViewModel(
                surahNumber = surahNumber,
                initialAyah = initialAyah,
                quranRepository = quranRepository,
                translationRepository = translationRepository,
                latinTransliterationRepository = latinTransliterationRepository,
                memorizationRepository = memorizationRepository,
                mutashabihatRepository = mutashabihatRepository,
                preferencesRepository = preferencesRepository,
                madinahLineLayoutRepository = madinahLineLayoutRepository,
                wordTimingRepository = wordTimingRepository,
                savedState = extras.createSavedStateHandle()
            ) as T
        }
    }
}
