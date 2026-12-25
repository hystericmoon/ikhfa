package com.example.ui.surahlist

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import com.example.IkhfaAppGraph
import com.example.data.AppLanguage
import com.example.data.AudioLoopMode
import com.example.data.AudioPlaybackState
import com.example.data.ReadingBookmark
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.data.SurahQueueItem
import com.example.memorization.AyahMemorizationEntity
import com.example.memorization.MemorizationStatus
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.room.GemState
import com.example.ui.theme.IkhfaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SurahListScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun waitForTag(tag: String, timeoutMs: Long = 5_000) {
        rule.waitUntil(timeoutMs) {
            rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun stripToListMappingCoversAll30JuzIncludingMidSurahStarts() = runBlocking {
        val repo = IkhfaAppGraph.get(ctx).quranRepository
        val surahs = repo.getSurahs()
        val juzs = repo.getJuzs()

        assertEquals(114, surahs.size)
        assertEquals(30, juzs.size)

        var midSurahCount = 0
        for (juz in 1..30) {
            val info = juzs.first { it.number == juz }
            val index = surahIndexForJuz(surahs, juzs, juz)
            assertTrue("Juz $juz must resolve to a valid index", index in surahs.indices)
            val resolved = surahs[index]
            assertEquals("Juz $juz maps to its starting surah", info.startSurah, resolved.number)
            assertTrue("Resolved surah contains juz $juz", juz in resolved.juzNumbers)
            if (info.startAyah > 1) {
                midSurahCount++
                assertEquals(
                    "Mid-surah juz $juz resolves its starting ayah",
                    info.startAyah,
                    resolved.startAyahForJuz(juz)
                )
            }
        }
        // Juz 2 (2:142), Juz 3 (2:253), Juz 4 (3:93), etc. start mid-surah.
        assertTrue("Expected mid-surah juz starts", midSurahCount >= 15)

        // Check reverse mapping (list index -> juz).
        assertEquals(1, juzForSurahIndex(surahs, 0)) // Al-Faatiha -> Juz 1
        assertEquals(29, juzForSurahIndex(surahs, 66)) // Al-Mulk -> Juz 29
        assertEquals(30, juzForSurahIndex(surahs, 77)) // An-Naba -> Juz 30
    }

    @Test
    fun hairlineShareAndGemStateReflectMemorizedAndLearningCounts() {
        val baqara = SurahInfo(
            number = 2,
            arabicName = "البقرة",
            transliteration = "Al-Baqara",
            englishName = "The Cow",
            indonesianName = "Sapi",
            ayahCount = 10,
            revelationType = RevelationType.MEDINAN,
            bismillah = null,
            juzNumbers = listOf(1, 2, 3),
            juzStartAyahs = mapOf(1 to 1, 2 to 142, 3 to 253)
        )

        // Untouched
        assertEquals(0f, surahMemorizedShare(baqara, null), 0.001f)
        assertEquals(GemState.NOT_STARTED, surahGemState(baqara, null))

        // Only learning: hairline stays 0, gem is LEARNING
        val learningEntities = (1..3).map {
            AyahMemorizationEntity(surah = 2, ayah = it, juz = 1, status = MemorizationStatus.MEMORIZING.name)
        }
        val learningMap = surahMemorizationProgress(learningEntities)
        assertEquals(0f, surahMemorizedShare(baqara, learningMap[2]), 0.001f)
        assertEquals(GemState.LEARNING, surahGemState(baqara, learningMap[2]))

        // 4 memorized + 2 learning = 0.4 hairline, gem is LEARNING
        val partialEntities = (1..4).map {
            AyahMemorizationEntity(surah = 2, ayah = it, juz = 1, status = MemorizationStatus.MEMORIZED.name)
        } + (5..6).map {
            AyahMemorizationEntity(surah = 2, ayah = it, juz = 1, status = MemorizationStatus.MEMORIZING.name)
        }
        val partialMap = surahMemorizationProgress(partialEntities)
        assertEquals(0.4f, surahMemorizedShare(baqara, partialMap[2]), 0.001f)
        assertEquals(GemState.LEARNING, surahGemState(baqara, partialMap[2]))

        // All 10 memorized = 1.0 hairline, gem is KNOWN
        val fullEntities = (1..10).map {
            AyahMemorizationEntity(surah = 2, ayah = it, juz = 1, status = MemorizationStatus.MEMORIZED.name)
        }
        val fullMap = surahMemorizationProgress(fullEntities)
        assertEquals(1f, surahMemorizedShare(baqara, fullMap[2]), 0.001f)
        assertEquals(GemState.KNOWN, surahGemState(baqara, fullMap[2]))
    }

    @Test
    fun headerSearchHidesJuzStripAndBackClosesSearchFirst() {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        var backCalls = 0

        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SurahListScreen(
                        viewModel = vm,
                        onNavigateBack = { backCalls++ },
                        onOpenSurah = { _, _ -> }
                    )
                }
            }
        }

        waitForTag("surah_item_1")
        rule.onNodeWithTag("juz_strip").assertIsDisplayed()

        // Open header search
        rule.onNodeWithTag("quran_search_btn").performClick()
        waitForTag("search_surah_input")

        // Typing hides JuzStrip and filters list to Al-Mulk (67)
        rule.onNode(hasSetTextAction()).performTextInput("Mulk")
        waitForTag("surah_item_67")
        rule.onNodeWithTag("juz_strip").assertDoesNotExist()

        // Back closes search without leaving the screen and restores JuzStrip
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag("juz_strip")
        assertEquals(0, backCalls)
        rule.onNodeWithTag("search_surah_input").assertDoesNotExist()
    }

    @Test
    fun juzStripJumpOpensMidSurahAyahWhenSelected() {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        var opened: Pair<Int, Int>? = null

        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SurahListScreen(
                        viewModel = vm,
                        onOpenSurah = { s, a -> opened = s to a }
                    )
                }
            }
        }

        waitForTag("surah_item_1")
        // Jump to Juz 2 (starts at Al-Baqara 2:142)
        rule.onNodeWithTag("juz_strip").performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        rule.waitForIdle()
        rule.onNodeWithTag("juz_strip").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Juz 2")
        )

        // Clicking Al-Baqara opens directly at ayah 142
        rule.onNodeWithTag("surah_item_2").performClick()
        assertEquals(2 to 142, opened)
    }

    @Test
    fun queueSelectionPreservesExactTapOrderAndLoopMode() {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        var queueMode by mutableStateOf(true)
        var playedQueue: List<SurahQueueItem>? = null
        var playedLoop: AudioLoopMode? = null

        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SurahListScreen(
                        viewModel = vm,
                        isQueueSelectMode = queueMode,
                        onQueueSelectModeChange = { queueMode = it },
                        onOpenSurah = { _, _ -> },
                        onPlaySurahQueue = { q, loop ->
                            playedQueue = q
                            playedLoop = loop
                        }
                    )
                }
            }
        }

        waitForTag("surah_item_3")
        // Tap 3, then 1, then 2 -> order must be [3, 1, 2]
        rule.onNodeWithTag("surah_item_3").performClick()
        rule.onNodeWithTag("surah_item_1").performClick()
        rule.onNodeWithTag("surah_item_2").performClick()

        // Deselect 1 and re-select -> order becomes [3, 2, 1]
        rule.onNodeWithTag("surah_item_1").performClick()
        rule.onNodeWithTag("surah_item_1").performClick()

        // Cycle loop mode once: LOOP_ALL_QUEUE -> OFF
        rule.onNodeWithTag("queue_select_loop_toggle").performClick()
        rule.onNodeWithTag("play_selected_surahs_btn").performClick()

        assertEquals(listOf(3, 2, 1), playedQueue?.map { it.surah })
        assertEquals(AudioLoopMode.OFF, playedLoop)
        assertEquals(false, queueMode)
    }

    @Test
    fun miniPlayerControlsMeet48dpAndHeaderActionsWork() {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        var resumed = 0
        var toggledQueue = 0
        var openedDisplay = 0

        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SurahListScreen(
                        viewModel = vm,
                        audioState = AudioPlaybackState(
                            isPlaying = true,
                            surah = 2,
                            currentAyah = 255,
                            rangeStartAyah = 1,
                            rangeEndAyah = 286
                        ),
                        savedBookmarks = listOf(ReadingBookmark(67, 1)),
                        lastReadBookmark = ReadingBookmark(2, 255),
                        onOpenSurah = { _, _ -> },
                        onResumeReading = { resumed++ },
                        onToggleQueue = { toggledQueue++ },
                        onOpenDisplay = { openedDisplay++ }
                    )
                }
            }
        }

        waitForTag("surah_list_mini_player")
        listOf(
            "mini_player_stop",
            "mini_player_loop",
            "mini_player_prev_surah",
            "mini_player_play_pause",
            "mini_player_next_surah"
        ).forEach { tag ->
            rule.onNodeWithTag(tag)
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        // Last-read status resumes reading
        rule.onNodeWithTag("room_status").performClick()
        assertEquals(1, resumed)

        // More menu exposes Listen queue and Reading display
        rule.onNodeWithTag("quran_more_menu_btn").performClick()
        waitForTag("quran_menu_queue")
        rule.onNodeWithTag("quran_menu_queue").performClick()
        assertEquals(1, toggledQueue)

        rule.onNodeWithTag("quran_more_menu_btn").performClick()
        waitForTag("quran_menu_display")
        rule.onNodeWithTag("quran_menu_display").performClick()
        assertEquals(1, openedDisplay)

        // Saved bookmarks button opens the sheet with the saved bookmark
        rule.onNodeWithTag("surah_list_bookmarks_btn").performClick()
        waitForTag("saved_bookmarks_sheet")
        rule.onNodeWithTag("saved_bookmark_item_67_1").assertIsDisplayed()
        rule.onNodeWithText("Al-Mulk").assertIsDisplayed()
    }

    @Test
    fun continueBarResumesAndStandsAsideForSearchAndAudio() {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        var resumed = 0
        var audio by mutableStateOf(AudioPlaybackState())

        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SurahListScreen(
                        viewModel = vm,
                        audioState = audio,
                        lastReadBookmark = ReadingBookmark(2, 255),
                        onOpenSurah = { _, _ -> },
                        onResumeReading = { resumed++ }
                    )
                }
            }
        }

        waitForTag("surah_list_continue_bar")
        rule.onNodeWithText("Al-Baqara 2:255").assertIsDisplayed()
        // The bar says where to go on, so the title does not say it a second time.
        rule.onNodeWithTag("room_status").assertDoesNotExist()
        rule.onNodeWithTag("surah_list_continue_bar").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, resumed)

        rule.onNodeWithTag("quran_search_btn").performClick()
        waitForTag("search_surah_input")
        rule.onNodeWithTag("surah_list_continue_bar").assertDoesNotExist()
        rule.onNodeWithContentDescription("Back").performClick()
        waitForTag("surah_list_continue_bar")

        audio = AudioPlaybackState(isPlaying = true, surah = 2, currentAyah = 1, rangeStartAyah = 1, rangeEndAyah = 286)
        waitForTag("surah_list_mini_player")
        rule.onNodeWithTag("surah_list_continue_bar").assertDoesNotExist()
        rule.onNodeWithTag("room_status").assertExists()
    }

    private val miniPlayerControls = listOf(
        "mini_player_loop",
        "mini_player_prev_surah",
        "mini_player_play_pause",
        "mini_player_next_surah",
        "mini_player_stop"
    )

    private fun showPlaying(fontScale: Float, onToggle: () -> Unit = {}) {
        val graph = IkhfaAppGraph.get(ctx)
        val vm = SurahListViewModel(graph.quranRepository, graph.memorizationRepository)
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                IkhfaTheme {
                    ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                        SurahListScreen(
                            viewModel = vm,
                            audioState = AudioPlaybackState(
                                isPlaying = true,
                                surah = 2,
                                currentAyah = 255,
                                rangeStartAyah = 1,
                                rangeEndAyah = 286
                            ),
                            onOpenSurah = { _, _ -> },
                            onToggleAudioPlayPause = onToggle
                        )
                    }
                }
            }
        }
        waitForTag("surah_list_mini_player")
        // The names load in the background; until then the bar says "Surah 2".
        rule.waitUntil(10_000) {
            rule.onAllNodesWithContentDescription("Al-Baqara, ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun barHeight() = rule.onNodeWithTag("surah_list_mini_player").getUnclippedBoundsInRoot().height

    private fun assertTargets(tags: List<String>) = tags.forEach {
        rule.onNodeWithTag(it).assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w891dp-h411dp-xhdpi")
    fun miniPlayerIsOneRowInLandscape() {
        showPlaying(fontScale = 1f)

        assertTrue("Bar is ${barHeight()}", barHeight() <= 72.dp)
        assertTargets(miniPlayerControls + "mini_player_open")
        rule.onNodeWithTag("mini_player_expand").assertDoesNotExist()
        rule.onNodeWithTag("mini_player_open").assert(
            SemanticsMatcher("says surah, ayah and reciter") { node ->
                val said = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }.joinToString()
                said.startsWith("Al-Baqara, ") && "255/286" in said &&
                    AudioPlaybackState().reciter.displayName in said
            }
        )
    }

    @Test
    fun miniPlayerIsOneRowWithLargeTextAndOpensForTheRest() {
        var toggled = 0
        showPlaying(fontScale = 2f, onToggle = { toggled++ })
        val hidden = listOf("mini_player_loop", "mini_player_prev_surah", "mini_player_next_surah", "mini_player_stop")

        assertTrue("Bar is ${barHeight()}", barHeight() <= 88.dp)
        assertTargets(listOf("mini_player_open", "mini_player_play_pause", "mini_player_expand"))
        hidden.forEach { rule.onNodeWithTag(it).assertDoesNotExist() }
        rule.onNodeWithTag("mini_player_play_pause").performClick()
        assertEquals(1, toggled)

        rule.onNodeWithContentDescription("Show player controls").performClick()
        assertTargets(miniPlayerControls + "mini_player_expand")

        rule.onNodeWithContentDescription("Hide player controls").performClick()
        hidden.forEach { rule.onNodeWithTag(it).assertDoesNotExist() }
    }
}
