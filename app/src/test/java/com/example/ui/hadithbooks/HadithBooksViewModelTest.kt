package com.example.ui.hadithbooks

import androidx.lifecycle.SavedStateHandle
import com.example.data.hadithbooks.HadithBook
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithBooksSource
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithSearchPage
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.data.hadithbooks.HadithSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HadithBooksViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSource : HadithBooksSource {
        override val catalog: List<HadithBook> = emptyList()
        override val states = MutableStateFlow<Map<String, HadithBookState>?>(mapOf("muslim" to HadithBookState.Ready(2)))
        val started = mutableListOf<String>()
        var last: HadithSearchRequest? = null
        val finished = mutableListOf<String>()
        var slow = "sample slow"
        /** Above one page only for the paging tests. */
        var sectionSize = 1
        var hits: Int? = null

        fun entryOf(id: Int) = HadithEntry("muslim", id, "$id", "$id", 1, "Sample", null, "sample text", null, emptyList())

        override suspend fun search(request: HadithSearchRequest, offset: Int, limit: Int): HadithSearchPage {
            started += request.query
            last = request
            delay(if (request.query == slow) 5_000 else 10)
            finished += request.query
            val total = hits ?: return HadithSearchPage(request.query.length, listOf(entryOf(1)), listOf(request.query))
            val page = (offset until minOf(total, offset + limit)).map { entryOf(it + 1) }
            return HadithSearchPage(total, page, listOf(request.query))
        }

        override fun download(bookKeys: Collection<String>) = Unit
        override fun cancel(bookKey: String) = Unit
        override fun remove(bookKey: String) = Unit
        override suspend fun sections(bookKey: String) = listOf(HadithSection(1, "Sample", sectionSize))
        override suspend fun sectionPage(bookKey: String, section: Int, offset: Int, limit: Int) =
            (offset until minOf(sectionSize, offset + limit)).map { entryOf(it + 1) }
        override suspend fun entry(bookKey: String, id: Int) = entryOf(id)
        override suspend fun findByNumber(bookKey: String, number: String): HadithEntry? = null
    }

    @Test
    fun `typing is debounced and a stale query is cancelled`() = runTest(dispatcher) {
        val source = FakeSource()
        val viewModel = HadithBooksViewModel(source, SavedStateHandle())
        advanceUntilIdle()

        viewModel.onQueryChange("sa")
        advanceTimeBy(100)
        viewModel.onQueryChange("sample slow")
        advanceTimeBy(HadithBooksViewModel.DEBOUNCE_MS + 1)
        viewModel.onQueryChange("sample fast")
        advanceUntilIdle()

        assertEquals(listOf("sample slow", "sample fast"), source.started)
        assertEquals(listOf("sample fast"), source.finished)
        assertEquals("sample fast", viewModel.uiState.value.resultsQuery)
        assertFalse(viewModel.uiState.value.searching)
    }

    @Test
    fun `back steps out one level at a time`() = runTest(dispatcher) {
        val viewModel = HadithBooksViewModel(FakeSource(), SavedStateHandle())
        advanceUntilIdle()
        viewModel.openBook("muslim")
        viewModel.openSection(1)
        advanceUntilIdle()
        viewModel.openDetail(viewModel.uiState.value.sectionEntries.single())

        assertTrue(viewModel.back())
        assertNull(viewModel.uiState.value.detail)
        assertEquals(1, viewModel.uiState.value.openSection)
        assertTrue(viewModel.back())
        assertNull(viewModel.uiState.value.openSection)
        assertEquals("muslim", viewModel.uiState.value.openBook)
        assertTrue(viewModel.back())
        assertNull(viewModel.uiState.value.openBook)
        assertFalse(viewModel.back())
    }

    @Test
    fun `saved state restores the screen after process death`() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val first = HadithBooksViewModel(FakeSource(), saved)
        advanceUntilIdle()
        first.onQueryChange("sample")
        first.openBook("muslim")
        first.openSection(1)
        first.openDetail(FakeSource().entryOf(2))
        advanceUntilIdle()

        val restored = HadithBooksViewModel(FakeSource(), saved)
        advanceUntilIdle()

        val state = restored.uiState.value
        assertEquals("sample", state.query)
        assertEquals("muslim", state.openBook)
        assertEquals(1, state.openSection)
        assertEquals(2, state.detail?.id)
        assertEquals("sample", state.resultsQuery)
    }

    @Test
    fun `a detail opened from elsewhere leaves on back`() = runTest(dispatcher) {
        val viewModel = HadithBooksViewModel(FakeSource(), SavedStateHandle())
        advanceUntilIdle()
        viewModel.openFromOutside("muslim:2", null)
        runCurrent()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.detail?.id)
        assertFalse(viewModel.back())
        assertFalse(viewModel.canStepBack(viewModel.uiState.value))
    }

    @Test
    fun `another book arriving keeps the reading place and the loaded results`() = runTest(dispatcher) {
        val source = FakeSource().apply {
            sectionSize = 230
            hits = 180
        }
        val viewModel = HadithBooksViewModel(source, SavedStateHandle())
        advanceUntilIdle()
        viewModel.onQueryChange("sample")
        advanceUntilIdle()
        viewModel.loadMoreResults()
        advanceUntilIdle()
        viewModel.openBook("muslim")
        viewModel.openSection(1)
        advanceUntilIdle()
        repeat(3) {
            viewModel.loadMoreSection()
            advanceUntilIdle()
        }
        assertEquals(200, viewModel.uiState.value.sectionEntries.size)
        assertEquals(100, viewModel.uiState.value.results!!.entries.size)

        source.hits = 190
        source.states.value = source.states.value!! + ("tirmidhi" to HadithBookState.Ready(3))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(200, state.sectionEntries.size)
        assertEquals("the new book is searched", 190, state.results!!.total)
        assertEquals(100, state.results!!.entries.size)
    }

    @Test
    fun `removing the open book returns to the shelf`() = runTest(dispatcher) {
        val source = FakeSource()
        val viewModel = HadithBooksViewModel(source, SavedStateHandle())
        advanceUntilIdle()
        viewModel.openBook("muslim")
        advanceUntilIdle()

        source.states.value = mapOf("muslim" to HadithBookState.NotDownloaded)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.openBook)
    }

    @Test
    fun `see all keeps the book and grade that narrowed the hits`() = runTest(dispatcher) {
        val source = FakeSource()
        val saved = SavedStateHandle()
        val viewModel = HadithBooksViewModel(source, saved)
        advanceUntilIdle()

        viewModel.openFromOutside(null, "sample", bookKey = "muslim", gradeWord = "sahih")
        advanceUntilIdle()
        assertEquals(HadithSearchRequest("sample", bookKeys = setOf("muslim"), gradeWord = "sahih"), source.last)
        assertEquals("muslim", viewModel.uiState.value.bookFilter)

        val restored = HadithBooksViewModel(source, saved)
        advanceUntilIdle()
        assertEquals("survives process death", "sahih", restored.uiState.value.gradeWord)

        restored.clearGrade()
        advanceUntilIdle()
        assertEquals(HadithSearchRequest("sample", bookKeys = setOf("muslim")), source.last)

        restored.openFromOutside(null, "sample")
        advanceUntilIdle()
        assertEquals("no filters asked, none kept", HadithSearchRequest("sample"), source.last)
    }
}
