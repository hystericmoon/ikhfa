package com.example.ui.hadith

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.HadithCategory
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.HadithSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HadithUiState(
    val categories: List<HadithCategory> = emptyList(),
    val selectedCategoryId: String = HadithRepository.CATEGORY_STARTER,
    val hadiths: List<HadithSummary> = emptyList(),
    val searchQuery: String = "",
    val showBookmarkedOnly: Boolean = false,
    val bookmarkedIds: Set<String> = emptySet(),
    val isLoadingList: Boolean = true,
    val listError: String? = null,
    val selectedDetail: HadithDetail? = null,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null
) {
    val filteredHadiths: List<HadithSummary>
        get() {
            val q = searchQuery.trim().lowercase()
            return hadiths.filter { item ->
                val matchesBookmark = !showBookmarkedOnly || item.id in bookmarkedIds
                val matchesQuery = q.isEmpty() || item.title.lowercase().contains(q)
                matchesBookmark && matchesQuery
            }
        }
}

class HadithViewModel(
    private val repository: HadithRepository,
    initialLanguage: AppLanguage
) : ViewModel() {

    private var currentLanguage: AppLanguage = initialLanguage
    private var categoryJob: Job? = null
    private var detailJob: Job? = null

    private val _uiState = MutableStateFlow(HadithUiState())
    val uiState: StateFlow<HadithUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.bookmarkedIds.collect { ids ->
                _uiState.update { it.copy(bookmarkedIds = ids) }
            }
        }
        loadInitial()
    }

    fun onLanguageChanged(language: AppLanguage) {
        if (language == currentLanguage) return
        currentLanguage = language
        selectCategory(_uiState.value.selectedCategoryId)
        _uiState.value.selectedDetail?.let { openHadith(it.id) }
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingList = true, listError = null) }
            val cats = runCatching { repository.getCategories() }.getOrDefault(emptyList())
            val starter = runCatching { repository.getStarterHadiths(currentLanguage) }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    categories = cats,
                    selectedCategoryId = HadithRepository.CATEGORY_STARTER,
                    hadiths = starter,
                    isLoadingList = false
                )
            }
        }
    }

    fun selectCategory(categoryId: String) {
        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedCategoryId = categoryId,
                    isLoadingList = true,
                    listError = null
                )
            }
            if (categoryId == HadithRepository.CATEGORY_STARTER) {
                val starter = repository.getStarterHadiths(currentLanguage)
                _uiState.update { it.copy(hadiths = starter, isLoadingList = false) }
            } else {
                val res = repository.getCategoryHadiths(categoryId, currentLanguage)
                res.onSuccess { list ->
                    _uiState.update { it.copy(hadiths = list, isLoadingList = false, listError = null) }
                }.onFailure { err ->
                    _uiState.update { it.copy(isLoadingList = false, listError = err.message) }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleBookmarkedOnly() {
        _uiState.update { it.copy(showBookmarkedOnly = !it.showBookmarkedOnly) }
    }

    fun toggleBookmark(hadithId: String) {
        viewModelScope.launch { repository.toggleBookmark(hadithId) }
    }

    fun openHadith(hadithId: String) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, detailError = null) }
            val res = repository.getHadithDetail(hadithId, currentLanguage)
            res.onSuccess { detail ->
                _uiState.update { it.copy(selectedDetail = detail, isLoadingDetail = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingDetail = false, detailError = err.message) }
            }
        }
    }

    fun closeHadithDetail() {
        detailJob?.cancel()
        detailJob = null
        _uiState.update { it.copy(selectedDetail = null, isLoadingDetail = false, detailError = null) }
    }

    class Factory(
        private val repository: HadithRepository,
        private val language: AppLanguage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HadithViewModel(repository, language) as T
        }
    }
}
