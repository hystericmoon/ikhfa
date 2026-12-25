package com.example.ui.reader

import android.content.Context
import android.os.Looper
import android.os.PowerManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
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

    @After
    fun tearDown() = database.close()

    private fun open(layout: ReaderLayoutMode, fontScale: Float): EveryAyahAudioPlayer {
        val quran = AssetQuranRepository(context)
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        val viewModel = ReaderViewModel(
            surahNumber = 67,
            initialAyah = 1,
            quranRepository = quran,
            translationRepository = QuranEncTranslationRepository(context, offline),
            latinTransliterationRepository = AssetLatinTransliterationRepository(context),
            memorizationRepository = MemorizationRepository(database.memorizationDao()),
            mutashabihatRepository = MutashabihatRepository(quran),
            preferencesRepository = DataStoreUserPreferencesRepository(context)
        )
        val player = EveryAyahAudioPlayer(context, offline)
        val preferences = ReaderPreferences(readerLayoutMode = layout, selectedTranslationKey = "")
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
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
            "16,260 790x1344",
            "-730,327 678x1253; 84,327 678x1253; 850,327 678x1253",
            "16,260 790x1190",
            "-730,327 678x1099; 84,327 678x1099; 850,327 678x1099"
        ), mushaf(1f))

    @Test
    fun `mushaf page is where it was at 200 percent text`() = check(
        listOf(
            "16,342 790x1119",
            "-730,409 678x1028; 84,409 678x1028; 850,409 678x1028",
            "16,342 790x1108",
            "-730,409 678x1017; 84,409 678x1017; 850,409 678x1017"
        ), mushaf(2f))

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun `mushaf page is where it was on a narrow phone`() = check(
        listOf(
            "16,260 688x1122",
            "-628,327 576x1031; 748,327 576x1031; 84,327 576x1031",
            "16,260 688x968",
            "-628,327 576x877; 748,327 576x877; 84,327 576x877"
        ), mushaf(1f))

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xhdpi")
    fun `mushaf page is where it was in landscape`() = check(
        listOf(
            "24,260 1734x384",
            "-1646,327 761x293; -801,327 761x293; 1822,327 761x293; 2667,327 761x293; 88,327 761x293; 933,327 761x293",
            "24,260 1734x230",
            "-1646,327 761x139; -801,327 761x139; 1822,327 761x139; 2667,327 761x139; 88,327 761x139; 933,327 761x139"
        ), mushaf(1f))

    @Test
    fun `ayah list starts where it did`() {
        open(ReaderLayoutMode.AYAH_BY_AYAH, 1f)
        check(
        listOf(
            "0,0 822x1782",
            "24,577 774x271"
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
        // 174px: the full-width bar this replaced.
        assertEquals(174, (root - (pill.positionInRoot.y - 10).roundToInt()))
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
