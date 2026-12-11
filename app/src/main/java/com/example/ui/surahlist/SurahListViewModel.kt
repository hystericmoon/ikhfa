package com.example.ui.surahlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.JuzInfo
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SurahListUiState {
    data object Loading : SurahListUiState
    data class Error(val message: String?) : SurahListUiState
    data class Success(
        val allSurahs: List<SurahInfo>,
        val filteredSurahs: List<SurahInfo>,
        val juzs: List<JuzInfo>,
        val searchQuery: String,
        val selectedJuz: Int?
    ) : SurahListUiState
}

class SurahListViewModel(
    private val quranRepository: QuranRepository
) : ViewModel() {

    private val rawData = MutableStateFlow<LoadState>(LoadState.Loading)
    private val searchQuery = MutableStateFlow("")
    private val selectedJuz = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<SurahListUiState> = combine(
        rawData,
        searchQuery,
        selectedJuz
    ) { load, query, juz ->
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
                    selectedJuz = juz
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
        private val quranRepository: QuranRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SurahListViewModel(quranRepository) as T
        }
    }
}
