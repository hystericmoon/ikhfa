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
import java.text.Normalizer
import java.util.Locale

enum class HadithCollectionFilter {
    ALL,
    BUKHARI,
    MUSLIM
}

enum class HadithGradeFilter {
    ALL,
    SAHIH,
    HASAN
}

data class HadithUiState(
    val allCategories: List<HadithCategory> = emptyList(),
    val categories: List<HadithCategory> = emptyList(),
    val selectedCategoryId: String = HadithRepository.CATEGORY_STARTER,
    val selectedSubcategoryId: String? = null,
    val hadiths: List<HadithSummary> = emptyList(),
    val savedHadiths: List<HadithSummary> = emptyList(),
    val searchQuery: String = "",
    val showOfflineOnly: Boolean = false,
    val showBookmarkedOnly: Boolean = false,
    val collectionFilter: HadithCollectionFilter = HadithCollectionFilter.ALL,
    val gradeFilter: HadithGradeFilter = HadithGradeFilter.ALL,
    val bookmarkedIds: Set<String> = emptySet(),
    val currentPage: Int = 1,
    val hasMorePages: Boolean = false,
    val isLoadingList: Boolean = true,
    val isLoadingMore: Boolean = false,
    val listError: String? = null,
    val selectedDetail: HadithDetail? = null,
    val isLoadingDetail: Boolean = false,
    val detailError: String? = null,
    val failedDetailId: String? = null
) {
    val activeCategoryId: String
        get() = selectedSubcategoryId ?: selectedCategoryId

    val subcategoriesForSelectedRoot: List<HadithCategory>
        get() = if (selectedCategoryId == HadithRepository.CATEGORY_STARTER) {
            emptyList()
        } else {
            allCategories.filter { it.parentId == selectedCategoryId }
        }

    val selectedSubcategory: HadithCategory?
        get() = selectedSubcategoryId?.let { id -> allCategories.firstOrNull { it.id == id } }

    val activeFilterCount: Int
        get() = (if (showOfflineOnly) 1 else 0) +
            (if (showBookmarkedOnly) 1 else 0) +
            (if (collectionFilter != HadithCollectionFilter.ALL) 1 else 0) +
            (if (gradeFilter != HadithGradeFilter.ALL) 1 else 0)

    val filteredHadiths: List<HadithSummary>
        get() {
            val q = normalizeForMatch(searchQuery.trim())
            val source = if (showBookmarkedOnly) savedWithLoaded() else hadiths
            return source.filter { item ->
                val matchesOffline = !showOfflineOnly || item.isOfflineCached
                val matchesBookmark = !showBookmarkedOnly || item.id in bookmarkedIds
                val matchesCollection = matchesCollectionFilter(item.attribution, collectionFilter)
                val matchesGrade = matchesGradeFilter(item.grade, gradeFilter)
                val matchesQuery = q.isEmpty() ||
                    normalizeForMatch(item.title).contains(q) ||
                    normalizeForMatch(item.attribution).contains(q) ||
                    normalizeForMatch(item.grade).contains(q)
                matchesOffline && matchesBookmark && matchesCollection && matchesGrade && matchesQuery
            }
        }

    // Saved spans every category; rows already loaded in the current list carry the freshest metadata
    private fun savedWithLoaded(): List<HadithSummary> {
        val loadedById = hadiths.associateBy { it.id }
        val savedIds = savedHadiths.mapTo(HashSet()) { it.id }
        return savedHadiths.map { loadedById[it.id] ?: it } + hadiths.filter { it.id !in savedIds }
    }

    companion object {
        private val combiningMarksRegex = Regex("\\p{Mn}+")

        internal fun normalizeForMatch(raw: String): String {
            if (raw.isBlank()) return ""
            val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
            return combiningMarksRegex.replace(decomposed, "").lowercase(Locale.ROOT)
        }

        internal fun matchesCollectionFilter(
            attribution: String,
            filter: HadithCollectionFilter
        ): Boolean {
            if (filter == HadithCollectionFilter.ALL) return true
            val norm = normalizeForMatch(attribution)
            if (norm.isEmpty()) return false
            val isAgreedUpon = norm.contains("agreed upon") ||
                norm.contains("muttafaq") ||
                norm.contains("متفق")
            return when (filter) {
                HadithCollectionFilter.ALL -> true
                HadithCollectionFilter.BUKHARI ->
                    isAgreedUpon || norm.contains("bukhari") || norm.contains("بخاري")
                HadithCollectionFilter.MUSLIM ->
                    isAgreedUpon || norm.contains("muslim") || norm.contains("مسلم")
            }
        }

        internal fun matchesGradeFilter(
            grade: String,
            filter: HadithGradeFilter
        ): Boolean {
            if (filter == HadithGradeFilter.ALL) return true
            val norm = normalizeForMatch(grade)
            if (norm.isEmpty()) return false
            return when (filter) {
                HadithGradeFilter.ALL -> true
                HadithGradeFilter.SAHIH ->
                    norm.contains("sahih") ||
                        norm.contains("shahih") ||
                        norm.contains("authentic") ||
                        norm.contains("صحيح")
                HadithGradeFilter.HASAN ->
                    norm.contains("hasan") ||
                        norm.contains("good") ||
                        norm.contains("حسن")
            }
        }
    }
}

class HadithViewModel(
    private val repository: HadithRepository,
    initialLanguage: AppLanguage
) : ViewModel() {

    private var currentLanguage: AppLanguage = initialLanguage
    private var categoryJob: Job? = null
    private var loadMoreJob: Job? = null
    private var detailJob: Job? = null
    private var categoriesTreeJob: Job? = null
    private var savedJob: Job? = null

    private val _uiState = MutableStateFlow(HadithUiState())
    val uiState: StateFlow<HadithUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.bookmarkedIds.collect { ids ->
                _uiState.update { it.copy(bookmarkedIds = ids) }
                refreshSaved()
            }
        }
        loadInitial()
    }

    fun onLanguageChanged(language: AppLanguage) {
        if (language == currentLanguage) return
        currentLanguage = language
        refreshCategoriesTree()
        val snapshot = _uiState.value
        loadCategoryPage(
            rootCategoryId = snapshot.selectedCategoryId,
            subcategoryId = snapshot.selectedSubcategoryId
        )
        refreshSaved()
        (snapshot.selectedDetail?.id ?: snapshot.failedDetailId)?.let { openHadith(it) }
    }

    private fun refreshSaved() {
        savedJob?.cancel()
        savedJob = viewModelScope.launch {
            val saved = runCatching { repository.getSavedHadiths(currentLanguage) }.getOrNull() ?: return@launch
            _uiState.update { it.copy(savedHadiths = saved) }
        }
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingList = true, listError = null) }
            val starterCats = runCatching { repository.getCategories() }.getOrDefault(emptyList())
            val starter = runCatching { repository.getStarterHadiths(currentLanguage) }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    allCategories = starterCats,
                    categories = starterCats.filter { cat -> cat.isRoot },
                    selectedCategoryId = HadithRepository.CATEGORY_STARTER,
                    selectedSubcategoryId = null,
                    hadiths = starter,
                    currentPage = 1,
                    hasMorePages = false,
                    isLoadingList = false
                )
            }
            refreshCategoriesTree()
        }
    }

    private fun refreshCategoriesTree() {
        categoriesTreeJob?.cancel()
        categoriesTreeJob = viewModelScope.launch {
            val allCats = runCatching {
                repository.getAllCategoriesWithSubcategories(currentLanguage)
            }.getOrDefault(emptyList())
            if (allCats.isNotEmpty()) {
                val roots = allCats.filter { it.isRoot }
                _uiState.update { current ->
                    current.copy(
                        allCategories = allCats,
                        categories = roots.ifEmpty { current.categories }
                    )
                }
            }
        }
    }

    fun selectCategory(categoryId: String) {
        loadCategoryPage(rootCategoryId = categoryId, subcategoryId = null)
    }

    fun selectCategoryAndSubcategory(rootCategoryId: String, subcategoryId: String?) {
        loadCategoryPage(rootCategoryId = rootCategoryId, subcategoryId = subcategoryId)
    }

    fun selectSubcategory(subcategoryId: String?) {
        val rootId = _uiState.value.selectedCategoryId
        loadCategoryPage(rootCategoryId = rootId, subcategoryId = subcategoryId)
    }

    private fun loadCategoryPage(rootCategoryId: String, subcategoryId: String?) {
        categoryJob?.cancel()
        loadMoreJob?.cancel()
        val targetId = subcategoryId ?: rootCategoryId
        categoryJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedCategoryId = rootCategoryId,
                    selectedSubcategoryId = subcategoryId,
                    currentPage = 1,
                    hasMorePages = false,
                    isLoadingList = true,
                    isLoadingMore = false,
                    listError = null
                )
            }
            if (targetId == HadithRepository.CATEGORY_STARTER) {
                val starter = repository.getStarterHadiths(currentLanguage)
                _uiState.update {
                    it.copy(
                        hadiths = starter,
                        currentPage = 1,
                        hasMorePages = false,
                        isLoadingList = false,
                        listError = null
                    )
                }
            } else {
                val res = repository.getCategoryHadithsPage(targetId, currentLanguage, page = 1)
                res.onSuccess { pageResult ->
                    _uiState.update {
                        it.copy(
                            hadiths = pageResult.items,
                            currentPage = pageResult.currentPage,
                            hasMorePages = pageResult.hasMore,
                            isLoadingList = false,
                            listError = null
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            hadiths = emptyList(),
                            isLoadingList = false,
                            hasMorePages = false,
                            listError = err.message.orEmpty()
                        )
                    }
                }
            }
        }
    }

    fun loadMoreHadiths() {
        val snapshot = _uiState.value
        val targetId = snapshot.activeCategoryId
        if (!snapshot.hasMorePages || snapshot.isLoadingMore || snapshot.isLoadingList) return
        if (targetId == HadithRepository.CATEGORY_STARTER) return

        val nextPage = snapshot.currentPage + 1
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val res = repository.getCategoryHadithsPage(targetId, currentLanguage, page = nextPage)
            res.onSuccess { pageResult ->
                _uiState.update { current ->
                    if (current.activeCategoryId != targetId) return@update current
                    val existingIds = current.hadiths.mapTo(HashSet()) { it.id }
                    val appended = pageResult.items.filter { existingIds.add(it.id) }
                    current.copy(
                        hadiths = current.hadiths + appended,
                        currentPage = pageResult.currentPage,
                        hasMorePages = pageResult.hasMore && appended.isNotEmpty(),
                        isLoadingMore = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleOfflineOnly() {
        _uiState.update { it.copy(showOfflineOnly = !it.showOfflineOnly) }
    }

    fun toggleBookmarkedOnly() {
        _uiState.update { it.copy(showBookmarkedOnly = !it.showBookmarkedOnly) }
        refreshSaved()
    }

    fun setBookmarkedOnly(enabled: Boolean) {
        _uiState.update { it.copy(showBookmarkedOnly = enabled) }
        if (enabled) refreshSaved()
    }

    fun setCollectionFilter(filter: HadithCollectionFilter) {
        _uiState.update { it.copy(collectionFilter = filter) }
    }

    fun setGradeFilter(filter: HadithGradeFilter) {
        _uiState.update { it.copy(gradeFilter = filter) }
    }

    fun resetFilters(preserveBookmarked: Boolean = false) {
        _uiState.update {
            it.copy(
                showOfflineOnly = false,
                showBookmarkedOnly = if (preserveBookmarked) it.showBookmarkedOnly else false,
                collectionFilter = HadithCollectionFilter.ALL,
                gradeFilter = HadithGradeFilter.ALL
            )
        }
    }

    fun toggleBookmark(hadithId: String) {
        viewModelScope.launch { repository.toggleBookmark(hadithId) }
    }

    fun openHadith(hadithId: String) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetail = true, detailError = null, failedDetailId = null) }
            val res = repository.getHadithDetail(hadithId, currentLanguage)
            res.onSuccess { detail ->
                _uiState.update { current ->
                    val enriched = current.hadiths.map { item ->
                        if (item.id == detail.id) {
                            item.copy(
                                isOfflineCached = true,
                                attribution = detail.attribution.ifBlank { item.attribution },
                                grade = detail.grade.ifBlank { item.grade }
                            )
                        } else {
                            item
                        }
                    }
                    current.copy(
                        hadiths = enriched,
                        selectedDetail = detail,
                        isLoadingDetail = false
                    )
                }
                refreshSaved()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingDetail = false, detailError = err.message.orEmpty(), failedDetailId = hadithId)
                }
            }
        }
    }

    fun closeHadithDetail() {
        detailJob?.cancel()
        detailJob = null
        _uiState.update {
            it.copy(selectedDetail = null, isLoadingDetail = false, detailError = null, failedDetailId = null)
        }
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
