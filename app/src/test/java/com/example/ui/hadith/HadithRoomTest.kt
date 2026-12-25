package com.example.ui.hadith

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.ReaderPreferences
import com.example.data.hadithbooks.HadithBookState
import com.example.data.hadithbooks.HadithBooksCatalog
import com.example.data.hadithbooks.HadithBooksSource
import com.example.data.hadithbooks.HadithFailure
import com.example.data.hadithbooks.HadithSearchPage
import com.example.data.hadithbooks.HadithSearchRequest
import com.example.data.hadithbooks.HadithSection
import com.example.data.hadithbooks.HadithBooksFixtures
import com.example.data.hadithbooks.HadithBooksFixtures.Row
import com.example.data.hadithbooks.HadithBooksRepository
import com.example.data.hadithbooks.HadithEntry
import com.example.data.hadithbooks.HadithSnippets
import com.example.data.hadithbooks.HadithTextNormalizer
import com.example.data.hadithbooks.HadithTransfer
import com.example.recognition.RecognitionEngine
import com.example.recognition.RecognizedWord
import com.example.ui.components.HadithHubTab
import com.example.ui.hadithbooks.HadithBooksViewModel
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class HadithRoomTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val root = File(context.filesDir, "hadith-room-${System.nanoTime()}")

    @After
    fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private var tab by mutableStateOf(HadithHubTab.BOOKS)

    private fun books(): HadithBooksViewModel {
        val rows = listOf(Row("1", "نص", "sample text one", "contoh satu"), Row("2", "نص", "sample text two", "contoh dua"))
        val fixtures = listOf(HadithBooksFixtures.fixture("bukhari", rows), HadithBooksFixtures.fixture("muslim", rows))
        val repository = HadithBooksRepository(
            root, File(root, "downloads"),
            { url -> HadithTransfer { HadithBooksFixtures.fetch(fixtures)(url) } }, scope, fixtures.map { it.book }
        )
        runBlocking { repository.states.first { it != null } }
        return HadithBooksViewModel(repository, SavedStateHandle())
    }

    /** Offline: only the bundled starter hadith. */
    private fun essentialsRepository() = HadithRepository(
        context,
        OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
    )

    private fun show(booksViewModel: HadithBooksViewModel, essentials: HadithViewModel? = null) {
        rule.setContent {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                IkhfaTheme {
                    HadithRoom(
                        booksViewModel, essentials, ReaderPreferences(), recognitionEngineFactory = null,
                        activeTab = tab, onSelectTab = { tab = it }, onNavigateBack = {}
                    )
                }
            }
        }
    }

    private fun exists(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    private fun waitForTag(tag: String) = rule.waitUntil(15_000) { exists(tag) }

    /** For view model state: the main looper has to run for it to arrive. */
    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(15_000) {
        rule.waitForIdle()
        condition()
    }
    private fun waitForNoTag(tag: String) = rule.waitUntil(15_000) { !exists(tag) }

    @Test
    fun `opens on six books only when one is downloaded`() {
        assertEquals(HadithHubTab.LIBRARY, defaultHadithTab(null))
        assertEquals(HadithHubTab.LIBRARY, defaultHadithTab(mapOf("bukhari" to HadithBookState.NotDownloaded)))
        assertEquals(HadithHubTab.LIBRARY, defaultHadithTab(mapOf("bukhari" to HadithBookState.Downloading(50))))
        assertEquals(
            HadithHubTab.BOOKS,
            defaultHadithTab(mapOf("bukhari" to HadithBookState.NotDownloaded, "muslim" to HadithBookState.Ready(2)))
        )
    }

    @Test
    fun `four tabs select`() {
        show(books(), HadithViewModel(essentialsRepository(), AppLanguage.ENGLISH))
        val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        listOf("hadith_tab_books", "hadith_tab_essentials", "hadith_tab_saved", "hadith_tab_topics").forEach {
            rule.onNodeWithTag(it).assert(isTab)
        }
        rule.onNodeWithTag("hadith_tab_books").assertIsSelected()
        rule.onNodeWithTag("hadith_tab_topics").performClick()
        waitForTag("hadith_topics_list")
        rule.onNodeWithTag("hadith_tab_topics").assertIsSelected()
        assertEquals(HadithHubTab.TOPICS, tab)
    }

    @Test
    fun `every book is a row that downloads itself or by its button`() {
        val viewModel = books()
        show(viewModel)
        waitForTag("hadithbook_download_bukhari")
        rule.onNodeWithTag("hadithbook_row_bukhari")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertContentDescriptionEquals("Sahih al-Bukhari, 2 hadith, not downloaded")
        rule.onNodeWithTag("hadithbook_download_muslim").assertExists()
        assertEquals(false, exists("hadithbook_more_bukhari"))
        rule.onNodeWithTag("hadithbook_row_muslim").performScrollTo().performClick()
        waitForTag("hadithbooks_confirm")
        assertEquals(HadithBookState.NotDownloaded, viewModel.uiState.value.states?.get("muslim"))
    }

    @Test
    fun `a busy book only cancels and a failed one offers another try`() {
        val source = FixedBooks(
            mapOf(
                "bukhari" to HadithBookState.Queued,
                "muslim" to HadithBookState.Downloading(42),
                "abudawud" to HadithBookState.Preparing,
                "tirmidhi" to HadithBookState.Failed(HadithFailure.NETWORK),
                "nasai" to HadithBookState.Ready(5)
            )
        )
        show(HadithBooksViewModel(source, SavedStateHandle()))
        waitForTag("hadithbook_row_bukhari")
        fun spoken(key: String) = rule.onNodeWithTag("hadithbook_row_$key")
            .fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        assertEquals(true, spoken("bukhari").endsWith("Waiting to download"))
        // Quarter steps, not every percent.
        assertEquals(true, spoken("muslim").endsWith("Downloading 25%"))
        assertEquals(true, spoken("abudawud").endsWith("Preparing search…"))
        assertEquals(true, spoken("tirmidhi").endsWith("Download failed. Check your connection."))
        assertEquals("Sunan an-Nasa'i, 5 hadith, downloaded", spoken("nasai"))
        listOf("bukhari", "muslim", "abudawud").forEach { key ->
            rule.onNodeWithTag("hadithbook_row_$key").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            rule.onNodeWithTag("hadithbook_cancel_$key").performScrollTo().performClick()
        }
        assertEquals(listOf("bukhari", "muslim", "abudawud"), source.cancelled)
        rule.onNodeWithTag("hadithbook_download_tirmidhi")
            .assertContentDescriptionEquals("Retry downloading Jami' at-Tirmidhi")
    }

    @Test
    fun `removing a book is in its row menu and asks first`() {
        val viewModel = books()
        show(viewModel)
        waitForTag("hadithbook_download_bukhari")
        viewModel.download(listOf("bukhari"))
        waitForTag("hadithbook_more_bukhari")
        rule.onNodeWithTag("hadithbook_more_bukhari").performScrollTo().performClick()
        waitForTag("hadithbook_remove_bukhari")
        rule.onNodeWithTag("hadithbook_remove_bukhari").performClick()
        waitForTag("hadithbooks_confirm")
        assertEquals(true, viewModel.uiState.value.states?.get("bukhari") is HadithBookState.Ready)
        rule.onNodeWithTag("hadithbooks_confirm").performClick()
        waitForTag("hadithbook_download_bukhari")
    }

    @Test
    fun `a metered download asks first`() {
        val viewModel = books()
        show(viewModel)
        waitForTag("hadithbook_download_bukhari")
        rule.onNodeWithTag("hadithbook_download_bukhari").performScrollTo().performClick()
        waitForTag("hadithbooks_confirm")
        assertEquals(HadithBookState.NotDownloaded, viewModel.uiState.value.states?.get("bukhari"))
    }

    @Test
    fun `essentials and saved keep their own lists`() {
        val repository = essentialsRepository()
        val viewModel = HadithViewModel(repository, AppLanguage.ENGLISH)
        tab = HadithHubTab.LIBRARY
        show(books(), viewModel)
        waitFor { viewModel.uiState.value.hadiths.size > 2 }
        val (first, second) = viewModel.uiState.value.hadiths.map { it.id }
        runBlocking { repository.toggleBookmark(second) }
        waitFor { viewModel.uiState.value.savedHadiths.size == 1 }
        waitForTag("hadith_card_$first")

        tab = HadithHubTab.SAVED
        waitForTag("hadith_saved_list")
        waitForNoTag("hadith_list")
        rule.onNode(hasTestTag("hadith_card_$second") and hasAnyAncestor(hasTestTag("hadith_saved_list"))).assertExists()
        waitForNoTag("hadith_card_$first")

        tab = HadithHubTab.LIBRARY
        waitForNoTag("hadith_saved_list")
        waitForTag("hadith_card_$first")
    }

    @Test
    fun `an active filter is a chip that removes it`() {
        val viewModel = HadithViewModel(essentialsRepository(), AppLanguage.ENGLISH)
        tab = HadithHubTab.LIBRARY
        show(books(), viewModel)
        viewModel.setGradeFilter(HadithGradeFilter.SAHIH)
        viewModel.toggleOfflineOnly()
        waitForTag("hadith_chip_grade")
        rule.onNodeWithContentDescription("Filters, 2 on").assertExists()
        rule.onNodeWithTag("hadith_chip_grade").performClick()
        waitForNoTag("hadith_chip_grade")
        assertEquals(HadithGradeFilter.ALL, viewModel.uiState.value.gradeFilter)
        rule.onNodeWithContentDescription("Filters, 1 on").assertExists()
    }

    @Test
    fun `back steps from a hadith to its chapter, the chapters and the books`() {
        val viewModel = books()
        show(viewModel)
        waitForTag("hadithbook_download_bukhari")
        viewModel.download(listOf("bukhari"))
        waitForTag("hadithbook_more_bukhari")
        rule.onNodeWithTag("hadithbook_row_bukhari").performScrollTo().performClick()
        waitForTag("hadithbooks_chapter_1")
        rule.onNodeWithTag("hadithbooks_chapter_1").performClick()
        waitForTag("hadithbook_hit_bukhari_1")
        rule.onNodeWithTag("hadithbook_hit_bukhari_1").performClick()
        waitForTag("hadithbooks_detail")
        waitForNoTag("hadith_tab_books")

        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag("hadithbooks_section")
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag("hadithbooks_chapters")
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag("hadithbooks_shelf")
        rule.onNodeWithTag("hadith_tab_books").assertIsSelected()
    }

    private fun marked(english: String?, indonesian: String?, arabic: String?, query: String, id: Boolean): List<String> {
        val entry = HadithEntry("bukhari", 1, "1", null, 1, "", arabic, english, indonesian, emptyList())
        val words = HadithTextNormalizer.tokens(query).map { it.word }
        val snippet = HadithSnippets.of(entry, words, id)!!
        return snippet.highlights.map { snippet.text.substring(it.first, it.last + 1) }
    }

    @Test
    fun `matches are marked in English, Indonesian and Arabic typed without diacritics`() {
        assertEquals(listOf("sample"), marked("a sample text", null, null, "sample", id = false))
        assertEquals(listOf("contoh"), marked("a sample text", "sebuah contoh teks", null, "contoh", id = true))
        assertEquals(listOf("نَصٌّ"), marked(null, null, "هَذَا نَصٌّ", "نص", id = false))
    }

    @Test
    fun `covered words are never read out`() {
        val engine = object : RecognitionEngine {
            override fun start() {}
            override fun stop() {}
            override val words = emptyFlow<RecognizedWord>()
        }
        val detail = HadithDetail("1", "Sample", "كلمة أولى", "sample", "", "", "", emptyList(), emptyList(), "en")
        rule.setContent {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                IkhfaTheme { HadithHifzSheet(detail, ReaderPreferences(), { engine }, onDismiss = {}) }
            }
        }
        waitForTag("hadith_hidden_word_0")
        rule.onNodeWithTag("hadith_hidden_word_0").assert(hasContentDescription("Hidden word", substring = true))
        rule.onAllNodes(hasText("كلمة", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().let { assertEquals(0, it.size) }
        rule.onAllNodes(hasContentDescription("كلمة", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().let { assertEquals(0, it.size) }
    }
}

/** Books that stay in the states they are given, and remember what was cancelled. */
private class FixedBooks(initial: Map<String, HadithBookState>) : HadithBooksSource {
    val cancelled = mutableListOf<String>()
    override val catalog = HadithBooksCatalog.books
    override val states = MutableStateFlow<Map<String, HadithBookState>?>(
        catalog.associate { it.key to (initial[it.key] ?: HadithBookState.NotDownloaded) }
    )
    override fun download(bookKeys: Collection<String>) {}
    override fun cancel(bookKey: String) { cancelled += bookKey }
    override fun remove(bookKey: String) {}
    override suspend fun search(request: HadithSearchRequest, offset: Int, limit: Int) =
        HadithSearchPage(0, emptyList(), emptyList())
    override suspend fun sections(bookKey: String): List<HadithSection> = emptyList()
    override suspend fun sectionPage(bookKey: String, section: Int, offset: Int, limit: Int): List<HadithEntry> = emptyList()
    override suspend fun entry(bookKey: String, id: Int): HadithEntry? = null
    override suspend fun findByNumber(bookKey: String, number: String): HadithEntry? = null
}
