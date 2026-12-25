package com.example.ui.reader

import android.content.Context
import android.os.Looper
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssetLatinTransliterationRepository
import com.example.data.AssetQuranRepository
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.EveryAyahAudioPlayer
import com.example.data.MutashabihatRepository
import com.example.data.QuranEncTranslationRepository
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.ReadingBookmark
import com.example.data.TafsirRepository
import com.example.data.UserPreferencesRepository
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.GeminiTajweedCoachEngine
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.data.AppLanguage
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ReaderLayoutSwitchTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, MemorizationDatabase::class.java)
        .allowMainThreadQueries().build()
    private val quran = AssetQuranRepository(context)
    private val writes = mutableListOf<Pair<Int, Int>>()
    private var preferences by mutableStateOf(ReaderPreferences())
    private lateinit var viewModel: ReaderViewModel
    private val switchedTo = mutableListOf<Pair<Int, Int>>()

    private var player: EveryAyahAudioPlayer? = null

    @After
    fun tearDown() {
        closeReader(if (::viewModel.isInitialized) viewModel else null, player)
        database.close()
    }

    private fun open(
        surah: Int,
        layout: ReaderLayoutMode,
        lastRead: ReadingBookmark? = null,
        openedByLayoutSwitch: Boolean = false
    ) {
        preferences = ReaderPreferences(readerLayoutMode = layout, bookmark = lastRead, selectedTranslationKey = "")
        val stored = DataStoreUserPreferencesRepository(context)
        val recording = object : UserPreferencesRepository by stored {
            override suspend fun saveBookmark(surahNumber: Int, ayahNumber: Int) {
                writes += surahNumber to ayahNumber
                this@ReaderLayoutSwitchTest.preferences = this@ReaderLayoutSwitchTest.preferences.copy(bookmark = ReadingBookmark(surahNumber, ayahNumber))
            }
        }
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        viewModel = ReaderViewModel(
            surahNumber = surah,
            initialAyah = 1,
            quranRepository = quran,
            translationRepository = QuranEncTranslationRepository(context, offline),
            latinTransliterationRepository = AssetLatinTransliterationRepository(context),
            memorizationRepository = MemorizationRepository(database.memorizationDao()),
            mutashabihatRepository = MutashabihatRepository(quran),
            preferencesRepository = recording
        )
        val player = EveryAyahAudioPlayer(context, offline)
        this.player = player
        val tafsir = TafsirRepository(context, offline)
        val coach = GeminiTajweedCoachEngine(context, offline)
        rule.setContent {
            ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                MaterialTheme {
                    ReaderScreen(
                        viewModel = viewModel,
                        audioPlayer = player,
                        tafsirRepository = tafsir,
                        tajweedCoachEngine = coach,
                        preferences = preferences,
                        onToggleLayoutMode = { preferences = preferences.copy(readerLayoutMode = it) },
                        onToggleMushafDisplayStyle = {},
                        onPlaybackSpeedChange = {},
                        onPauseGapChange = {},
                        onNavigateBack = {},
                        onNavigateToSurah = {},
                        onJumpToSurahAyah = { _, _ -> },
                        onOpenRecite = { _, _, _ -> },
                        onOpenCommuteMode = { _, _, _ -> },
                        onOpenAppearance = {},
                        onOpenSettings = {},
                        openedByLayoutSwitch = openedByLayoutSwitch,
                        onSwitchToListAt = { s, a -> switchedTo += s to a }
                    )
                }
            }
        }
        waitFor { (viewModel.uiState.value as? ReaderUiState.Success)?.activeMushafPage != null }
    }

    /** Loading finishes on IO and resumes on the main looper, which the test has to drain. */
    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(30_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun exists(tag: String) = rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun waitForTag(tag: String) = waitFor { exists(tag) }

    private fun shownPage() = (viewModel.uiState.value as ReaderUiState.Success).activeMushafPage!!.pageNumber

    /** Past the delay after which a reading position is stored. */
    private fun settle() {
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    private fun toggleLayout() {
        // Scrolling collapses the header to a pill.
        if (exists("reader_collapsed_header_pill")) rule.onNodeWithTag("reader_collapsed_header_pill").performClick()
        waitForTag("reader_toggle_mushaf_btn")
        val before = preferences.readerLayoutMode
        rule.onNodeWithTag("reader_toggle_mushaf_btn").performClick()
        rule.waitForIdle()
        assertNotEquals(before, preferences.readerLayoutMode)
    }

    private fun turnToPage(page: Int) {
        if (exists("reader_collapsed_header_pill")) rule.onNodeWithTag("reader_collapsed_header_pill").performClick()
        waitForTag("mushaf_next_page_btn")
        rule.onNodeWithTag("mushaf_next_page_btn").performClick()
        waitFor { shownPage() == page }
    }

    @Test
    fun `switching to the list does not move last read back to the opened surah`() {
        open(1, ReaderLayoutMode.MUSHAF_PAGE)
        turnToPage(2)
        settle()
        assertEquals(2 to 1, writes.last())
        writes.clear()

        toggleLayout()
        waitForTag("reader_ayah_list")
        settle()

        assertEquals("the page is in the next surah", listOf(2 to 1), switchedTo)
        assertEquals(emptyList<Pair<Int, Int>>(), writes)
    }

    @Test
    fun `the list opens at the first ayah of the mushaf page`() {
        open(2, ReaderLayoutMode.MUSHAF_PAGE, ReadingBookmark(2, 1))
        turnToPage(3)
        settle()
        val first = runBlocking { quran.getMushafPage(3)!!.ayat.first() }
        writes.clear()

        toggleLayout()
        settle()

        waitForTag("ayah_item_${first.ayah}")
        rule.onNodeWithTag("ayah_item_${first.ayah}").assertIsDisplayed()
        assertEquals(emptyList<Pair<Int, Int>>(), writes)
    }

    @Test
    fun `the reader opened by a switch does not count as reading`() {
        open(2, ReaderLayoutMode.AYAH_BY_AYAH, ReadingBookmark(1, 1), openedByLayoutSwitch = true)
        waitForTag("reader_ayah_list")
        settle()

        assertEquals(emptyList<Pair<Int, Int>>(), writes)
    }

    @Test
    fun `the mushaf opens on the page of the ayah being read`() {
        open(2, ReaderLayoutMode.AYAH_BY_AYAH, ReadingBookmark(2, 1))
        waitForTag("reader_ayah_list")
        rule.onNodeWithTag("reader_ayah_list").performScrollToIndex(100)
        rule.onNodeWithTag("reader_ayah_list").performTouchInput { swipeUp(startY = centerY, endY = centerY - 60f) }
        settle()
        val ayah = writes.last().second
        val expected = runBlocking { quran.getPageNumberForAyah(2, ayah) }
        writes.clear()

        toggleLayout()
        waitForTag("mushaf_15line_container")
        settle()

        waitFor { shownPage() == expected }
        assertEquals(emptyList<Pair<Int, Int>>(), writes)

        toggleLayout()
        settle()

        waitForTag("ayah_item_$ayah")
        assertEquals(emptyList<Pair<Int, Int>>(), writes)
    }
}
