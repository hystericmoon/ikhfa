package com.example.ui.hadithbooks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.hadithbooks.HadithBook
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithBooksSource
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithSearchPage
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.data.hadithbooks.HadithSection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HadithBooksUiState(
    /** Null until the installed books are known. */
    val states: Map<String, HadithBookState>? = null,
    val query: String = "",
    val bookFilter: String? = null,
    val hideWeak: Boolean = false,
    /** A grade carried over from unified search; shown as a removable chip. */
    val gradeWord: String? = null,
    val searching: Boolean = false,
    /** Results of [resultsQuery]; stale ones stay on screen while the next search runs. */
    val results: HadithSearchPage? = null,
    val resultsQuery: String = "",
    val openBook: String? = null,
    val sections: List<HadithSection> = emptyList(),
    val openSection: Int? = null,
    val sectionEntries: List<HadithEntry> = emptyList(),
    val detailRef: String? = null,
    val detail: HadithEntry? = null,
    /** The number that the last jump did not find. */
    val jumpMissing: String? = null
) {
    val installed: Set<String>
        get() = states.orEmpty().filterValues { it is HadithBookState.Ready }.keys
}

class HadithBooksViewModel(
    private val source: HadithBooksSource,
    private val saved: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HadithBooksUiState(
            states = source.states.value,
            query = saved[KEY_QUERY] ?: "",
            bookFilter = saved[KEY_FILTER],
            hideWeak = saved[KEY_HIDE_WEAK] ?: false,
            gradeWord = saved[KEY_GRADE],
            openBook = saved[KEY_BOOK],
            openSection = saved[KEY_SECTION],
            detailRef = saved[KEY_DETAIL]
        )
    )
    val uiState: StateFlow<HadithBooksUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var sectionJob: Job? = null
    private var detailJob: Job? = null
    private var loadingMore = false
    private var knownInstalled: Set<String>? = null
    private var resultsRequest: HadithSearchRequest? = null

    val catalog: List<HadithBook> get() = source.catalog

    init {
        viewModelScope.launch {
            source.states.collect { states -> _uiState.update { it.copy(states = states) } }
        }
        // Books arriving or leaving change what every screen can show.
        viewModelScope.launch {
            source.states
                .map { states -> states?.filterValues { it is HadithBookState.Ready }?.keys?.toSet() }
                .distinctUntilChanged()
                .collect { installed -> if (installed != null) onInstalledChanged(installed) }
        }
    }

    private fun onInstalledChanged(installed: Set<String>) {
        val before = knownInstalled
        knownInstalled = installed
        // Other books coming and going must not move the reader inside the open one.
        fun changed(bookKey: String) = before == null || (bookKey in before) != (bookKey in installed)
        val state = _uiState.value
        if (state.openBook != null && state.openBook !in installed) {
            setBook(null)
        }
        if (state.detailRef != null && state.detailRef.substringBefore(':') !in installed) {
            closeDetail()
        }
        if (state.bookFilter != null && state.bookFilter !in installed) {
            saved[KEY_FILTER] = null
            _uiState.update { it.copy(bookFilter = null) }
        }
        _uiState.value.openBook?.takeIf(::changed)?.let { book ->
            loadSections(book)
            _uiState.value.openSection?.let(::loadSection)
        }
        _uiState.value.detailRef?.takeIf { changed(it.substringBefore(':')) }?.let(::loadDetail)
        search(debounce = false, keepLoaded = true)
    }

    // Search

    fun onQueryChange(query: String) {
        saved[KEY_QUERY] = query
        _uiState.update { it.copy(query = query) }
        search(debounce = true)
    }

    fun setBookFilter(bookKey: String?) {
        saved[KEY_FILTER] = bookKey
        _uiState.update { it.copy(bookFilter = bookKey) }
        search(debounce = false)
    }

    fun setHideWeak(hide: Boolean) {
        saved[KEY_HIDE_WEAK] = hide
        _uiState.update { it.copy(hideWeak = hide) }
        search(debounce = false)
    }

    fun clearGrade() {
        setGrade(null)
        search(debounce = false)
    }

    private fun setGrade(gradeWord: String?) {
        saved[KEY_GRADE] = gradeWord
        _uiState.update { it.copy(gradeWord = gradeWord) }
    }

    fun clearFilters() {
        saved[KEY_FILTER] = null
        saved[KEY_HIDE_WEAK] = false
        setGrade(null)
        _uiState.update { it.copy(bookFilter = null, hideWeak = false) }
        search(debounce = false)
    }

    private fun request(state: HadithBooksUiState) = HadithSearchRequest(
        query = state.query.trim(),
        bookKeys = state.bookFilter?.let(::setOf),
        hideWeak = state.hideWeak,
        gradeWord = state.gradeWord
    )

    /** [keepLoaded]: the same search run again loads as many results as are on screen. */
    private fun search(debounce: Boolean, keepLoaded: Boolean = false) {
        searchJob?.cancel()
        loadingMore = false
        val state = _uiState.value
        if (state.query.isBlank()) {
            resultsRequest = null
            _uiState.update { it.copy(searching = false, results = null, resultsQuery = "") }
            return
        }
        _uiState.update { it.copy(searching = true) }
        searchJob = viewModelScope.launch {
            if (debounce) delay(DEBOUNCE_MS)
            val request = request(state)
            val loaded = state.results?.entries?.size ?: 0
            val limit = if (keepLoaded && request == resultsRequest) {
                maxOf(loaded, HadithBooksSource.PAGE_SIZE)
            } else {
                HadithBooksSource.PAGE_SIZE
            }
            val page = source.search(request, limit = limit)
            ensureActive()
            resultsRequest = request
            _uiState.update { it.copy(searching = false, results = page, resultsQuery = state.query) }
        }
    }

    fun loadMoreResults() {
        val state = _uiState.value
        val current = state.results ?: return
        if (state.searching || loadingMore || current.entries.size >= current.total) return
        loadingMore = true
        searchJob = viewModelScope.launch {
            val next = source.search(request(state), offset = current.entries.size)
            ensureActive()
            _uiState.update { it.copy(results = current.copy(entries = current.entries + next.entries)) }
            loadingMore = false
        }
    }

    // Browsing

    fun openBook(bookKey: String) {
        setBook(bookKey)
        loadSections(bookKey)
    }

    private fun setBook(bookKey: String?) {
        saved[KEY_BOOK] = bookKey
        saved[KEY_SECTION] = null
        _uiState.update {
            it.copy(openBook = bookKey, sections = emptyList(), openSection = null, sectionEntries = emptyList(), jumpMissing = null)
        }
    }

    private fun loadSections(bookKey: String) {
        viewModelScope.launch {
            val sections = source.sections(bookKey)
            _uiState.update { if (it.openBook == bookKey) it.copy(sections = sections) else it }
        }
    }

    fun openSection(number: Int) {
        saved[KEY_SECTION] = number
        _uiState.update { it.copy(openSection = number, sectionEntries = emptyList()) }
        loadSection(number)
    }

    private fun loadSection(number: Int) {
        val book = _uiState.value.openBook ?: return
        sectionJob?.cancel()
        sectionJob = viewModelScope.launch {
            val entries = source.sectionPage(book, number, 0)
            _uiState.update { it.copy(sectionEntries = entries) }
        }
    }

    fun loadMoreSection() {
        val state = _uiState.value
        val book = state.openBook ?: return
        val number = state.openSection ?: return
        val total = state.sections.firstOrNull { it.number == number }?.count ?: return
        if (sectionJob?.isActive == true || state.sectionEntries.size >= total) return
        sectionJob = viewModelScope.launch {
            val next = source.sectionPage(book, number, state.sectionEntries.size)
            _uiState.update { it.copy(sectionEntries = it.sectionEntries + next) }
        }
    }

    fun jumpTo(number: String) {
        val book = _uiState.value.openBook ?: return
        val wanted = number.trim()
        if (wanted.isEmpty()) return
        viewModelScope.launch {
            val entry = source.findByNumber(book, wanted)
            if (entry == null) _uiState.update { it.copy(jumpMissing = wanted) } else openDetail(entry)
        }
    }

    // Detail

    fun openDetail(entry: HadithEntry) {
        detailJob?.cancel()
        saved[KEY_DETAIL] = entry.ref
        _uiState.update { it.copy(detailRef = entry.ref, detail = entry, jumpMissing = null) }
    }

    private fun loadDetail(ref: String) {
        val book = ref.substringBefore(':')
        val id = ref.substringAfter(':').toIntOrNull() ?: return
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            val entry = source.entry(book, id)
            if (entry == null) closeDetail() else _uiState.update { it.copy(detail = entry) }
        }
    }

    /** Previous (-1) or next (+1) hadith of the same book. */
    fun step(delta: Int) {
        val current = _uiState.value.detail ?: return
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            source.entry(current.bookKey, current.id + delta)?.let(::showStepped)
        }
    }

    private fun showStepped(entry: HadithEntry) {
        saved[KEY_DETAIL] = entry.ref
        _uiState.update { it.copy(detailRef = entry.ref, detail = entry) }
    }

    private fun closeDetail() {
        detailJob?.cancel()
        saved[KEY_DETAIL] = null
        _uiState.update { it.copy(detailRef = null, detail = null) }
    }

    // Entry from elsewhere, and Back

    /** Opens the detail or the results that another screen asked for. Back then returns there. */
    fun openFromOutside(ref: String?, query: String?, bookKey: String? = null, gradeWord: String? = null) {
        if (ref != null) {
            saved[KEY_EXTERNAL] = EXTERNAL_DETAIL
            saved[KEY_DETAIL] = ref
            _uiState.update { it.copy(detailRef = ref, detail = null) }
            loadDetail(ref)
        } else if (query != null) {
            saved[KEY_EXTERNAL] = EXTERNAL_QUERY
            setBook(null)
            closeDetail()
            saved[KEY_FILTER] = bookKey
            saved[KEY_HIDE_WEAK] = false
            setGrade(gradeWord)
            _uiState.update { it.copy(bookFilter = bookKey, hideWeak = false) }
            onQueryChange(query)
        }
    }

    /** One level up. False when there is nothing left here and the screen itself should be left. */
    fun back(): Boolean {
        val state = _uiState.value
        val external: String? = saved[KEY_EXTERNAL]
        return when {
            state.detailRef != null -> {
                if (external == EXTERNAL_DETAIL) return false
                closeDetail()
                true
            }
            state.openSection != null -> {
                saved[KEY_SECTION] = null
                _uiState.update { it.copy(openSection = null, sectionEntries = emptyList()) }
                true
            }
            state.openBook != null -> {
                setBook(null)
                true
            }
            state.query.isNotEmpty() -> {
                if (external == EXTERNAL_QUERY) return false
                onQueryChange("")
                true
            }
            else -> false
        }
    }

    /** True when [back] would handle it here. */
    fun canStepBack(state: HadithBooksUiState): Boolean {
        val external: String? = saved[KEY_EXTERNAL]
        return when {
            state.detailRef != null -> external != EXTERNAL_DETAIL
            state.openSection != null || state.openBook != null -> true
            else -> state.query.isNotEmpty() && external != EXTERNAL_QUERY
        }
    }

    fun download(bookKeys: Collection<String>) = source.download(bookKeys)
    fun cancelDownload(bookKey: String) = source.cancel(bookKey)
    fun remove(bookKey: String) = source.remove(bookKey)

    companion object {
        const val DEBOUNCE_MS = 200L
        private const val KEY_QUERY = "books.query"
        private const val KEY_FILTER = "books.filter"
        private const val KEY_HIDE_WEAK = "books.hideWeak"
        private const val KEY_GRADE = "books.grade"
        private const val KEY_BOOK = "books.book"
        private const val KEY_SECTION = "books.section"
        private const val KEY_DETAIL = "books.detail"
        private const val KEY_EXTERNAL = "books.external"
        private const val EXTERNAL_DETAIL = "detail"
        private const val EXTERNAL_QUERY = "query"
    }
}
