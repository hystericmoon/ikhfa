package com.example.ui.reader

import android.content.Context
import android.os.Looper
import android.os.PowerManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.toSize
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.GeminiTajweedCoachEngine
import com.example.ui.glass.LocalGlassEnabled
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.IOException
import kotlin.math.roundToInt

/**
 * The floating bars must not move or resize the Quran page. The expected pixels were measured with
 * the full-width bars they replaced.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ReaderPageUnchangedTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, MemorizationDatabase::class.java)
        .allowMainThreadQueries().build()

    private var viewModel: ReaderViewModel? = null
    private var player: EveryAyahAudioPlayer? = null

    @After
    fun tearDown() {
        closeReader(viewModel, player)
        database.close()
    }

    /** With [asSystem] the text size is the phone's own setting, which Android 14 does not scale evenly. */
    private fun open(
        layout: ReaderLayoutMode,
        fontScale: Float,
        asSystem: Boolean = false,
        surah: Int = 67,
        ayah: Int = 1,
        tajweed: Boolean = false
    ): EveryAyahAudioPlayer {
        if (asSystem) RuntimeEnvironment.setFontScale(fontScale)
        val quran = AssetQuranRepository(context)
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        val viewModel = ReaderViewModel(
            surahNumber = surah,
            initialAyah = ayah,
            quranRepository = quran,
            translationRepository = QuranEncTranslationRepository(context, offline),
            latinTransliterationRepository = AssetLatinTransliterationRepository(context),
            memorizationRepository = MemorizationRepository(database.memorizationDao()),
            mutashabihatRepository = MutashabihatRepository(quran),
            preferencesRepository = DataStoreUserPreferencesRepository(context)
        )
        val player = EveryAyahAudioPlayer(context, offline)
        this.viewModel = viewModel
        this.player = player
        val preferences = ReaderPreferences(
            readerLayoutMode = layout, selectedTranslationKey = "", tajweedColorsEnabled = tajweed
        )
        rule.setContent {
            val system = LocalDensity.current
            val density = if (asSystem) system else Density(system.density, fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                    ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                        ReaderScreen(
                            viewModel = viewModel,
                            audioPlayer = player,
                            tafsirRepository = TafsirRepository(context, offline),
                            tajweedCoachEngine = GeminiTajweedCoachEngine(context, offline),
                            preferences = preferences,
                            onToggleLayoutMode = {},
                            onToggleMushafDisplayStyle = {},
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
        }
        waitFor { (viewModel.uiState.value as? ReaderUiState.Success)?.activeMushafPage != null }
        return player
    }

    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(30_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun bounds(tag: String): String {
        waitFor { rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        // Unclipped, so pages waiting off screen in the pager are measured too.
        return rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes()
            .map { n ->
                "${n.positionInRoot.x.roundToInt()},${n.positionInRoot.y.roundToInt()} ${n.size.width}x${n.size.height}"
            }
            .sorted().joinToString("; ")
    }

    private fun play(player: EveryAyahAudioPlayer) {
        val field = EveryAyahAudioPlayer::class.java.getDeclaredField("_state")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        (field.get(player) as MutableStateFlow<AudioPlaybackState>).value = AudioPlaybackState(
            surah = 67, currentAyah = 1, rangeStartAyah = 1, rangeEndAyah = 30, isPlaying = true
        )
        waitFor { rule.onAllNodes(hasTestTag("listen_player_bar")).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun mushaf(fontScale: Float): List<String> {
        val player = open(ReaderLayoutMode.MUSHAF_PAGE, fontScale)
        val idle = listOf(bounds("mushaf_horizontal_pager"), bounds("mushaf_15line_container"))
        play(player)
        return idle + bounds("mushaf_horizontal_pager") + bounds("mushaf_15line_container")
    }

    private fun check(expected: List<String>, actual: List<String>) {
        println("PAGE $actual")
        assertEquals(expected, actual)
    }

    @Test
    fun `mushaf page is where it was`() = check(
        listOf(
            "0,248 822x1384",
            "-802,319 782x1238; 20,319 782x1238; 842,319 782x1238",
            "0,248 822x1202",
            "-802,319 782x1056; 20,319 782x1056; 842,319 782x1056"
        ), mushaf(1f))

    @Test
    fun `mushaf page is where it was at 200 percent text`() = check(
        listOf(
            "0,330 822x1131",
            "-802,401 782x985; 20,401 782x985; 842,401 782x985",
            "0,330 822x1120",
            "-802,401 782x974; 20,401 782x974; 842,401 782x974"
        ), mushaf(2f))

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun `mushaf page is where it was on a narrow phone`() = check(
        listOf(
            "0,248 720x1162",
            "-700,319 680x1016; 20,319 680x1016; 740,319 680x1016",
            "0,248 720x980",
            "-700,319 680x834; 20,319 680x834; 740,319 680x834"
        ), mushaf(1f))

    /** The bars wait for a tap here, so the page has the whole window, or all of it above the player. */
    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    fun `mushaf page fills the window in landscape`() = check(
        listOf(
            "24,8 1734x806",
            "-1654,71 765x723; -797,71 765x723; 1814,71 765x723; 2671,71 765x723; 80,71 765x723; 937,71 765x723",
            "24,8 1734x482",
            "-1654,71 765x399; -797,71 765x399; 1814,71 765x399; 2671,71 765x399; 80,71 765x399; 937,71 765x399"
        ), mushaf(1f))

    private fun shown(tag: String) =
        rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private val bars = listOf("reader_expanded_header_pill", "mushaf_jump_page_btn", "reader_floating_toolbar")

    private fun barsShown(): List<Boolean> {
        waitFor { shown("mushaf_15line_container") }
        rule.waitForIdle()
        return bars.map { shown(it) }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    fun `in landscape the bars wait for a tap and never move the page`() {
        open(ReaderLayoutMode.MUSHAF_PAGE, 1f)
        assertEquals(listOf(false, false, false), barsShown())
        val page = bounds("mushaf_15line_container")

        // The way back is a button of its own, between the two pages.
        val button = rule.onNodeWithTag("reader_collapsed_header_pill").fetchSemanticsNode().boundsInRoot
        val words = rule.onAllNodes(hasTestTag("mushaf_15line_container"), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.boundsInRoot }.filter { it.width > 100f }
        assertEquals(2, words.size)
        assertEquals(96f, button.width) // 48dp to touch, around a circle of 40dp.
        assertTrue("$button covers words in $words", words.none { it.overlaps(button.deflate(8f)) })
        rule.onNodeWithTag("reader_collapsed_header_pill").performClick()
        assertEquals(listOf(true, true, true), barsShown())
        assertEquals(page, bounds("mushaf_15line_container"))

        // Turning with the buttons keeps them, a swipe puts them away.
        rule.onNodeWithTag("mushaf_next_page_btn").performClick()
        assertEquals(listOf(true, true, true), barsShown())
        rule.onNodeWithTag("mushaf_horizontal_pager").performTouchInput {
            swipe(Offset(width * 0.3f, height * 0.6f), Offset(width * 0.7f, height * 0.6f))
        }
        assertEquals(listOf(false, false, false), barsShown())

        // A tap on the page margin does the same as the button, both ways.
        repeat(2) { turn ->
            rule.onNodeWithTag("mushaf_horizontal_pager").performTouchInput { click(Offset(4f, height * 0.6f)) }
            assertEquals(List(3) { turn == 0 }, barsShown())
        }
    }

    @Test
    fun `in portrait the bars show on open without overlapping the mushaf page and toggle on tap`() {
        open(ReaderLayoutMode.MUSHAF_PAGE, 1f)
        assertEquals(listOf(true, true, true), barsShown())
        val rootWidth = rule.onRoot().fetchSemanticsNode().size.width.toFloat()
        val header = rule.onNodeWithTag("reader_expanded_header_pill").fetchSemanticsNode().boundsInRoot
        val mushaf = rule.onAllNodes(hasTestTag("mushaf_15line_container"), useUnmergedTree = true)
            .fetchSemanticsNodes().single { it.size.width > 100 && it.positionInRoot.x >= 0f && it.positionInRoot.x < rootWidth }.boundsInRoot
        val bottomBar = rule.onNodeWithTag("reader_floating_toolbar").fetchSemanticsNode().boundsInRoot
        assertTrue("Header $header overlaps Mushaf $mushaf", header.bottom <= mushaf.top + 1f)
        assertTrue("Mushaf $mushaf overlaps bottom bar $bottomBar", mushaf.bottom <= bottomBar.top + 1f)

        // Tapping the top margin hides all bars for optional full-screen reading.
        rule.onNodeWithTag("mushaf_horizontal_pager").performTouchInput { click(Offset(width * 0.5f, 8f)) }
        assertEquals(listOf(false, false, false), barsShown())
    }

    /** Reading the 15-line page at a text size: no word over another, none squashed, none out of reach. */
    private fun assertWordsReadable(fontScale: Float, mayScroll: Boolean = false, tajweed: Boolean = false) {
        // With tajweed colours on: pages 2 to 4, where many coloured words are wider than plain ones.
        if (tajweed) open(ReaderLayoutMode.MUSHAF_PAGE, fontScale, asSystem = true, surah = 2, ayah = 6, tajweed = true)
        else open(ReaderLayoutMode.MUSHAF_PAGE, fontScale, asSystem = true)
        waitFor { rule.onAllNodes(hasTestTag("mushaf_15line_container"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        val pages = rule.onAllNodes(hasTestTag("mushaf_15line_container"), useUnmergedTree = true).fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.x }
        val problems = mutableListOf<String>()
        var count = 0
        pages.forEachIndexed { index, page ->
            val scroll = page.children.singleOrNull { SemanticsProperties.VerticalScrollAxisRange in it.config }
            val words = (scroll ?: page).children.filter { SemanticsActions.OnClick in it.config }.map { word ->
                Rect(word.positionInRoot - page.positionInRoot, word.size.toSize())
            }
            count += words.size
            (scroll ?: page).children.filter { SemanticsActions.OnClick in it.config }.forEach { word ->
                val text = word.children.firstOrNull { SemanticsActions.GetTextLayoutResult in it.config } ?: return@forEach
                val layout = mutableListOf<TextLayoutResult>()
                    .also { text.config[SemanticsActions.GetTextLayoutResult].action!!(it) }.single()
                val left = text.positionInRoot.x + layout.getLineLeft(0)
                val right = text.positionInRoot.x + layout.getLineRight(0)
                // The word is clipped to its own box, so anything outside it is not drawn.
                if (left < word.positionInRoot.x - 1f || right > word.positionInRoot.x + word.size.width + 1f) {
                    problems += "page $index: ${layout.layoutInput.text} is cut off"
                }
            }
            if (scroll != null && !mayScroll) problems += "page $index scrolls"
            words.count { it.height < 20f }.let { if (it > 0) problems += "page $index: $it squashed words" }
            words.groupBy { it.center.y.roundToInt() }.values.forEach { line ->
                line.sortedBy { it.left }.zipWithNext { left, right ->
                    if (left.right > right.left + 1f) problems += "page $index: words overlap by ${left.right - right.left}px"
                }
            }
            if (scroll == null && words.any { it.bottom > page.size.height + 1f }) problems += "page $index: cut off below"
        }
        assertTrue("found $count words", count > 200)
        assertEquals(emptyList<String>(), problems.distinct())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `mushaf words are readable at normal text`() = assertWordsReadable(1f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `mushaf words are readable at 130 percent text`() = assertWordsReadable(1.3f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `mushaf words are readable at 200 percent text`() = assertWordsReadable(2f, mayScroll = true)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun `mushaf words are readable at normal text on a narrow phone`() = assertWordsReadable(1f)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun `mushaf words are readable at 200 percent text on a narrow phone`() = assertWordsReadable(2f, mayScroll = true)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    fun `mushaf words are readable in landscape`() = assertWordsReadable(1f, mayScroll = true)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `coloured mushaf words are whole and apart`() = assertWordsReadable(1f, tajweed = true)

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun `coloured mushaf words are whole and apart at 200 percent text on a narrow phone`() =
        assertWordsReadable(2f, mayScroll = true, tajweed = true)

    @Test
    fun `ayah list starts where it did`() {
        open(ReaderLayoutMode.AYAH_BY_AYAH, 1f)
        check(
        listOf(
            "0,0 822x1782",
            "24,331 774x271"
        ), listOf(bounds("reader_ayah_list"), bounds("ayah_item_1")))
    }

    /** The list's bottom padding follows the bar's height, so the bar must keep it. */
    @Test
    fun `ayah list keeps the room under it`() {
        open(ReaderLayoutMode.AYAH_BY_AYAH, 1f)
        waitFor { rule.onAllNodes(hasTestTag("toolbar_listen_btn")).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().size.height
        val pill = rule.onAllNodes(hasTestTag("reader_floating_toolbar")).fetchSemanticsNodes().first()
        // 146px: the slimmer floating pill dock.
        assertEquals(146, (root - (pill.positionInRoot.y - 10).roundToInt()))
    }

    @Test
    fun `glass source lenses on Android 13`() = assertSource(solid = false, lens = true, blur = false)

    @Test
    @Config(sdk = [31])
    fun `glass source only blurs on Android 12`() = assertSource(solid = false, lens = false, blur = true)

    @Test
    @Config(sdk = [30])
    fun `bars are solid before Android 12`() = assertSource(solid = false, lens = false, blur = false)

    @Test
    fun `bars are solid when the glass switch is off`() = assertSource(solid = true, lens = false, blur = false)

    @Test
    fun `bars are solid on Battery Saver`() {
        shadowOf(context.getSystemService(Context.POWER_SERVICE) as PowerManager).setIsPowerSaveMode(true)
        assertSource(solid = false, lens = false, blur = false)
    }

    private fun assertSource(solid: Boolean, lens: Boolean, blur: Boolean) {
        var source: ReaderGlassSource? = null
        rule.setContent {
            CompositionLocalProvider(LocalGlassEnabled provides !solid) { source = rememberReaderGlassSource() }
        }
        rule.waitForIdle()
        assertEquals(lens, source!!.backdrop != null)
        assertEquals(blur, source!!.hazeState != null)
    }
}
