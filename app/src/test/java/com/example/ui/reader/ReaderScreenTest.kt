package com.example.ui.reader

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.AssetLatinTransliterationRepository
import com.example.data.AssetQuranRepository
import com.example.data.AudioPlaybackState
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.EveryAyahAudioPlayer
import com.example.data.MushafDisplayStyle
import com.example.data.MutashabihatRepository
import com.example.data.QuranEncTranslationRepository
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.TafsirRepository
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.memorization.MemorizationStatus
import com.example.recognition.GeminiTajweedCoachEngine
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ReaderScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, MemorizationDatabase::class.java)
        .allowMainThreadQueries().build()
    private val quran = AssetQuranRepository(context)
    private var preferences by mutableStateOf(ReaderPreferences(selectedTranslationKey = ""))
    private lateinit var viewModel: ReaderViewModel
    private lateinit var player: EveryAyahAudioPlayer

    @After
    fun tearDown() {
        closeReader(if (::viewModel.isInitialized) viewModel else null, if (::player.isInitialized) player else null)
        database.close()
    }

    private fun open(
        surah: Int = 67,
        initialAyah: Int = 1,
        layout: ReaderLayoutMode = ReaderLayoutMode.AYAH_BY_AYAH
    ) {
        preferences = ReaderPreferences(readerLayoutMode = layout, selectedTranslationKey = "")
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        viewModel = ReaderViewModel(
            surahNumber = surah,
            initialAyah = initialAyah,
            quranRepository = quran,
            translationRepository = QuranEncTranslationRepository(context, offline),
            latinTransliterationRepository = AssetLatinTransliterationRepository(context),
            memorizationRepository = MemorizationRepository(database.memorizationDao()),
            mutashabihatRepository = MutashabihatRepository(quran),
            preferencesRepository = DataStoreUserPreferencesRepository(context)
        )
        player = EveryAyahAudioPlayer(context, offline)
        val tafsir = TafsirRepository(context, offline)
        val coach = GeminiTajweedCoachEngine(context, offline)
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    ReaderScreen(
                        viewModel = viewModel,
                        audioPlayer = player,
                        tafsirRepository = tafsir,
                        tajweedCoachEngine = coach,
                        preferences = preferences,
                        onToggleLayoutMode = { preferences = preferences.copy(readerLayoutMode = it) },
                        onToggleMushafDisplayStyle = { preferences = preferences.copy(mushafDisplayStyle = it) },
                        onPlaybackSpeedChange = {},
                        onPauseGapChange = {},
                        onNavigateBack = {},
                        onNavigateToSurah = {},
                        onJumpToSurahAyah = { _, _ -> },
                        onOpenRecite = { _, _, _ -> },
                        onOpenCommuteMode = { _, _, _ -> },
                        onOpenAppearance = {},
                        onOpenSettings = {}
                    )
                }
            }
        }
        waitFor { (viewModel.uiState.value as? ReaderUiState.Success)?.activeMushafPage != null }
    }

    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(30_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun waitForTag(tag: String) = waitFor {
        rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    @Suppress("UNCHECKED_CAST")
    private fun setPlayerState(state: AudioPlaybackState) {
        val field = EveryAyahAudioPlayer::class.java.getDeclaredField("_state")
        field.isAccessible = true
        (field.get(player) as MutableStateFlow<AudioPlaybackState>).value = state
    }

    @Test
    fun `opening lifts target ayah, tapping another switches selection, tapping again closes it`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("play_ayah_1")

        // Target ayah 1 starts lifted with all 5 actions; ayah 2 does not compose its action row.
        assertEquals(1, viewModel.selectedAyah.value)
        rule.onNodeWithTag("play_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("memorization_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("bookmark_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("tafsir_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("more_ayah_1").assertIsDisplayed()
        rule.onAllNodesWithTag("play_ayah_2").assertCountEquals(0)

        // Tapping ayah 2 moves selection to ayah 2 and collapses ayah 1.
        rule.onNodeWithTag("ayah_item_2").performClick()
        rule.waitForIdle()
        assertEquals(2, viewModel.selectedAyah.value)
        rule.onAllNodesWithTag("play_ayah_1").assertCountEquals(0)
        rule.onNodeWithTag("play_ayah_2").assertIsDisplayed()

        // Tapping ayah 2 again (on its text area, outside the action buttons) closes it.
        rule.onNodeWithTag("ayah_item_2").performTouchInput { click(Offset(centerX, 24f)) }
        rule.waitForIdle()
        assertNull(viewModel.selectedAyah.value)
        rule.onAllNodesWithTag("play_ayah_2").assertCountEquals(0)
    }

    @Test
    fun `playing audio lifts the playing ayah without stealing manual selection`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("play_ayah_1")
        assertEquals(1, viewModel.selectedAyah.value)

        // Start audio playback on ayah 2 while ayah 1 is manually selected.
        setPlayerState(
            AudioPlaybackState(
                surah = 67,
                currentAyah = 2,
                rangeStartAyah = 1,
                rangeEndAyah = 30,
                isPlaying = true
            )
        )
        waitForTag("play_ayah_2")

        // Manual selection stays on ayah 1, while ayah 2 is also lifted because it is playing.
        assertEquals(1, viewModel.selectedAyah.value)
        rule.onNodeWithTag("play_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("play_ayah_2").assertIsDisplayed()

        // Stopping audio drops ayah 2 back to flat while keeping ayah 1 selected.
        setPlayerState(AudioPlaybackState())
        rule.waitForIdle()
        assertEquals(1, viewModel.selectedAyah.value)
        rule.onNodeWithTag("play_ayah_1").assertIsDisplayed()
        rule.onAllNodesWithTag("play_ayah_2").assertCountEquals(0)
    }

    @Test
    fun `ayah exposes TalkBack custom actions and mark sheet updates memorization state`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("ayah_item_1")

        val node = rule.onNodeWithTag("ayah_item_1").fetchSemanticsNode()
        val actions = node.config[androidx.compose.ui.semantics.SemanticsActions.CustomActions]
        val labels = actions.map { it.label }
        assertTrue("Play custom action missing: $labels", labels.any { it.contains("Play", ignoreCase = true) })
        assertTrue("Mark custom action missing: $labels", labels.any { it.contains("memorization", ignoreCase = true) })
        assertTrue("Tafsir custom action missing: $labels", labels.any { it.contains("Tafsir", ignoreCase = true) })
        assertTrue("Word details custom action missing: $labels", labels.any { it.contains("Word details", ignoreCase = true) })
        assertTrue("Copy custom action missing: $labels", labels.any { it.contains("Copy", ignoreCase = true) })
        assertTrue("Share custom action missing: $labels", labels.any { it.contains("Share", ignoreCase = true) })

        // Open Mark sheet and mark ayah 1 as Memorized.
        rule.onNodeWithTag("memorization_ayah_1").performClick()
        waitForTag("mark_ayah_memorized_item")
        rule.onNodeWithTag("mark_ayah_memorized_item").performClick()
        waitFor {
            val state = viewModel.uiState.value as? ReaderUiState.Success
            state?.memorizationStatuses?.get(1) == MemorizationStatus.MEMORIZED
        }
        val stateDesc = rule.onNodeWithTag("ayah_item_1").fetchSemanticsNode()
            .config[SemanticsProperties.StateDescription]
        assertTrue("Expected Known in stateDescription, got: $stateDesc", stateDesc.contains("Known"))
    }

    @Test
    fun `more sheet shows Note, Compare voice, Word details, Copy and Share`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("more_ayah_1")

        rule.onNodeWithTag("more_ayah_1").performClick()
        waitForTag("ayah_more_sheet")

        rule.onNodeWithTag("note_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("voice_compare_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("word_details_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("copy_ayah_1").assertIsDisplayed()
        rule.onNodeWithTag("share_ayah_1").assertIsDisplayed()
    }

    @Test
    fun `mushaf quiet control row supports jump sheet and flow anchor controls`() {
        open(surah = 67, initialAyah = 1, layout = ReaderLayoutMode.MUSHAF_PAGE)
        waitForTag("mushaf_jump_page_btn")

        rule.onNodeWithTag("mushaf_recall_toggle_btn").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_style_15line").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_style_flow").assertIsDisplayed()

        // Tap "Page 562" to open jump sheet.
        rule.onNodeWithTag("mushaf_jump_page_btn").performClick()
        waitForTag("mushaf_jump_page_input")
        rule.onNodeWithTag("mushaf_jump_confirm_btn").performClick()
        rule.waitForIdle()

        // Switch to Flow mode and verify Read/Anchors/Recall appear in the quiet control row.
        rule.onNodeWithTag("mushaf_style_flow").performClick()
        waitForTag("mushaf_anchor_read")
        rule.onNodeWithTag("mushaf_anchor_highlight").assertIsDisplayed()
        rule.onNodeWithTag("mushaf_anchor_recall").assertIsDisplayed()
        assertEquals(MushafDisplayStyle.FLOW, preferences.mushafDisplayStyle)
    }

    @Test
    fun `mark surah and offline audio live in the unified more menu instead of header pills`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("reader_more_menu_btn")

        // Inline header pills are gone.
        rule.onAllNodesWithTag("header_mark_surah_btn").assertCountEquals(0)
        rule.onAllNodesWithTag("header_download_audio_btn").assertCountEquals(0)

        // Opening the top-right unified menu reveals both actions.
        rule.onNodeWithTag("reader_more_menu_btn").performClick()
        waitForTag("header_mark_surah_btn")
        rule.onNodeWithTag("header_mark_surah_btn").assertIsDisplayed()
        rule.onNodeWithTag("header_download_audio_btn").assertIsDisplayed()

        rule.onNodeWithTag("header_mark_surah_btn").performClick()
        waitForTag("reader_mark_sheet")
        rule.onNodeWithTag("reader_mark_sheet").assertIsDisplayed()
    }

    @Test
    fun `bottom action bar wraps tightly in expanded and collapsed states and aligns right when collapsed`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("reader_floating_toolbar")
        rule.waitForIdle()

        val rootWidth = rule.onRoot().fetchSemanticsNode().size.width.toFloat()
        val expandedBounds = rule.onNodeWithTag("reader_floating_toolbar").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Expanded bar should wrap content tightly, got ${expandedBounds.width} of $rootWidth",
            expandedBounds.width < rootWidth * 0.75f
        )

        // Scroll down to collapse the bottom bar into the compact play + expand pill.
        rule.onNodeWithTag("reader_ayah_list").performScrollToIndex(6)
        rule.onNodeWithTag("reader_ayah_list").performTouchInput {
            click(Offset(centerX, centerY))
            down(Offset(centerX, centerY))
            moveBy(Offset(0f, -120f))
            up()
        }
        waitForTag("toolbar_expand_btn")
        rule.waitForIdle()

        val collapsedBounds = rule.onNodeWithTag("reader_floating_toolbar").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Collapsed bar should wrap tightly, got ${collapsedBounds.width} of $rootWidth",
            collapsedBounds.width < rootWidth * 0.40f
        )
        assertTrue(
            "Collapsed bar should align to the right edge, got right=${collapsedBounds.right} vs $rootWidth",
            collapsedBounds.right >= rootWidth - 48f
        )
    }

    @Test
    fun `switching to another ayah syncs a paused player from a different surah`() {
        open(surah = 67, initialAyah = 1)
        waitForTag("ayah_item_2")

        // Simulate paused player left behind on An-Naba 78:4.
        setPlayerState(
            AudioPlaybackState(
                surah = 78,
                currentAyah = 4,
                rangeStartAyah = 1,
                rangeEndAyah = 40,
                isPlaying = false
            )
        )
        rule.waitForIdle()

        // Tapping ayah 2 in surah 67 switches the paused player target to 67:2.
        rule.onNodeWithTag("ayah_item_2").performClick()
        rule.waitForIdle()
        assertEquals(67, player.state.value.surah)
        assertEquals(2, player.state.value.currentAyah)
    }
}
