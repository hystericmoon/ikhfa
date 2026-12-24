package com.example.ui.surahlist

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.JuzInfo
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.ui.home.JuzStrength
import com.example.ui.home.juzStrengths
import com.example.ui.room.GemState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SurahMemorizationProgress(
    val memorizedCount: Int = 0,
    val memorizingCount: Int = 0
)

@Immutable
internal data class QuranMemorizationSummary(
    val juzStrengths: List<JuzStrength> = List(30) { JuzStrength.UNTOUCHED },
    val surahProgress: Map<Int, SurahMemorizationProgress> = emptyMap()
)

sealed interface SurahListUiState {
    data object Loading : SurahListUiState
    data class Error(val message: String?) : SurahListUiState
    data class Success(
        val allSurahs: List<SurahInfo>,
        val filteredSurahs: List<SurahInfo>,
        val juzs: List<JuzInfo>,
        val searchQuery: String,
        val selectedJuz: Int?,
        val juzStrengths: List<JuzStrength> = List(30) { JuzStrength.UNTOUCHED },
        val surahProgress: Map<Int, SurahMemorizationProgress> = emptyMap()
    ) : SurahListUiState
}

/** Counts memorized and learning ayat per surah once per change. */
internal fun surahMemorizationProgress(
    entities: List<AyahMemorizationEntity>
): Map<Int, SurahMemorizationProgress> {
    if (entities.isEmpty()) return emptyMap()
    val memorized = HashMap<Int, Int>()
    val memorizing = HashMap<Int, Int>()
    for (entity in entities) {
        when (entity.status) {
            MemorizationStatus.MEMORIZED.name ->
                memorized[entity.surah] = (memorized[entity.surah] ?: 0) + 1
            MemorizationStatus.MEMORIZING.name ->
                memorizing[entity.surah] = (memorizing[entity.surah] ?: 0) + 1
        }
    }
    val surahs = HashSet<Int>(memorized.size + memorizing.size).apply {
        addAll(memorized.keys)
        addAll(memorizing.keys)
    }
    return buildMap(surahs.size) {
        for (surah in surahs) {
            put(
                surah,
                SurahMemorizationProgress(
                    memorizedCount = memorized[surah] ?: 0,
                    memorizingCount = memorizing[surah] ?: 0
                )
            )
        }
    }
}

/** Fraction of a surah that is memorized (0..1), used for the row hairline. */
internal fun surahMemorizedShare(
    surah: SurahInfo,
    progress: SurahMemorizationProgress?
): Float {
    if (progress == null || surah.ayahCount <= 0 || progress.memorizedCount <= 0) return 0f
    return (progress.memorizedCount.toFloat() / surah.ayahCount.toFloat()).coerceIn(0f, 1f)
}

/** Gem state for one surah row from its memorized and learning counts. */
internal fun surahGemState(
    surah: SurahInfo,
    progress: SurahMemorizationProgress?
): GemState {
    if (progress == null) return GemState.NOT_STARTED
    return when {
        surah.ayahCount > 0 && progress.memorizedCount >= surah.ayahCount -> GemState.KNOWN
        progress.memorizedCount + progress.memorizingCount > 0 -> GemState.LEARNING
        else -> GemState.NOT_STARTED
    }
}

/**
 * List index of the surah where [juz] (1..30) begins, including juz that start mid-surah.
 * Returns -1 when [surahs] is empty.
 */
internal fun surahIndexForJuz(
    surahs: List<SurahInfo>,
    juzs: List<JuzInfo>,
    juz: Int
): Int {
    if (surahs.isEmpty()) return -1
    val targetJuz = juz.coerceIn(1, 30)
    val startSurah = juzs.firstOrNull { it.number == targetJuz }?.startSurah
    if (startSurah != null) {
        val exact = surahs.indexOfFirst { it.number == startSurah }
        if (exact >= 0) return exact
    }
    val contains = surahs.indexOfFirst { targetJuz in it.juzNumbers }
    if (contains >= 0) return contains
    val preceding = surahs.indexOfLast { (it.juzNumbers.firstOrNull() ?: Int.MAX_VALUE) <= targetJuz }
    return if (preceding >= 0) preceding else 0
}

/** The juz (1..30) shown for the surah at [index] in [surahs]. */
internal fun juzForSurahIndex(surahs: List<SurahInfo>, index: Int): Int {
    if (surahs.isEmpty()) return 1
    val clamped = index.coerceIn(0, surahs.lastIndex)
    return surahs[clamped].juzNumbers.firstOrNull()?.coerceIn(1, 30) ?: 1
}

class SurahListViewModel(
    private val quranRepository: QuranRepository,
    memorizationRepository: MemorizationRepository? = null
) : ViewModel() {

    private val rawData = MutableStateFlow<LoadState>(LoadState.Loading)
    private val searchQuery = MutableStateFlow("")
    private val selectedJuz = MutableStateFlow<Int?>(null)

    private val memorizationSummary: Flow<QuranMemorizationSummary> =
        memorizationRepository?.allEntities
            ?.map { entities ->
                QuranMemorizationSummary(
                    juzStrengths = juzStrengths(entities),
                    surahProgress = surahMemorizationProgress(entities)
                )
            }
            ?.flowOn(Dispatchers.Default)
            ?: flowOf(QuranMemorizationSummary())

    val uiState: StateFlow<SurahListUiState> = combine(
        rawData,
        searchQuery,
        selectedJuz,
        memorizationSummary
    ) { load, query, juz, mem ->
        when (load) {
            is LoadState.Loading -> SurahListUiState.Loading
            is LoadState.Error -> SurahListUiState.Error(load.message)
            is LoadState.Loaded -> {
                val filtered = filterSurahs(load.surahs, query, juz)
                SurahListUiState.Success(
                    allSurahs = load.surahs,
                    filteredSurahs = filtered,
                    juzs = load.juzs,
                    searchQuery = query,
                    selectedJuz = juz,
                    juzStrengths = mem.juzStrengths,
                    surahProgress = mem.surahProgress
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SurahListUiState.Loading
    )

    init {
        loadSurahs()
    }

    fun loadSurahs() {
        viewModelScope.launch {
            rawData.value = LoadState.Loading
            try {
                val surahs = quranRepository.getSurahs()
                val juzs = quranRepository.getJuzs()
                rawData.value = LoadState.Loaded(surahs, juzs)
            } catch (e: Exception) {
                rawData.value = LoadState.Error(e.localizedMessage)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onJuzSelected(juzNumber: Int?) {
        selectedJuz.value = if (selectedJuz.value == juzNumber) null else juzNumber
    }

    private sealed interface LoadState {
        data object Loading : LoadState
        data class Error(val message: String?) : LoadState
        data class Loaded(val surahs: List<SurahInfo>, val juzs: List<JuzInfo>) : LoadState
    }

    companion object {
        internal fun filterSurahs(
            surahs: List<SurahInfo>,
            query: String,
            selectedJuz: Int?
        ): List<SurahInfo> {
            val trimmed = query.trim().lowercase()
            val normalizedQuery = trimmed.replace("-", "").replace("'", "").replace(" ", "")
            return surahs.filter { surah ->
                val matchesJuz = selectedJuz == null || selectedJuz in surah.juzNumbers
                if (!matchesJuz) return@filter false
                if (trimmed.isEmpty()) return@filter true

                surah.number.toString() == trimmed ||
                    surah.arabicName.contains(trimmed) ||
                    surah.transliteration.lowercase().contains(trimmed) ||
                    surah.transliteration.lowercase().replace("-", "").replace("'", "").replace(" ", "")
                        .contains(normalizedQuery) ||
                    surah.englishName.lowercase().contains(trimmed) ||
                    surah.indonesianName.lowercase().contains(trimmed)
            }
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val memorizationRepository: MemorizationRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SurahListViewModel(quranRepository, memorizationRepository) as T
        }
    }
}
