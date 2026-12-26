package com.example.ui.reader

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.MutashabihatRepository
import com.example.data.QuranEncTranslationRepository
import com.example.data.ReaderLayoutMode
import com.example.data.ReaderPreferences
import com.example.data.ReciterOption
import com.example.data.ReciterWordTimings
import com.example.data.TafsirRepository
import com.example.data.WordTimingParser
import com.example.data.WordTimingRepository
import com.example.data.WordTimingSpan
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import com.example.recognition.GeminiTajweedCoachEngine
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class WordHighlightUiTest {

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

    private fun fakeTimingRepo(): WordTimingRepository {
        val parsed = WordTimingParser.parseJson(
            """{"version":1,"reciterId":"alafasy","everyAyahFolder":"Alafasy_128kbps","ayahCount":1,"meanConfidence":0.95,"ayahs":{"1:1":[[100,600],[600,1300],[1300,2100],[2100,3200]]}}"""
        )
        return object : WordTimingRepository {
            override fun hasTimings(reciterId: String): Boolean = reciterId == "alafasy"
            override suspend fun loadReciter(reciterId: String): Boolean = reciterId == "alafasy"
            override fun findActiveWordIndex(reciterId: String, surah: Int, ayah: Int, positionMs: Long): Int? =
                if (reciterId == "alafasy") parsed.findActiveWordIndex(surah, ayah, positionMs) else null
            override fun getAyahTimings(reciterId: String, surah: Int, ayah: Int): List<WordTimingSpan>? =
                if (reciterId == "alafasy") parsed.getAyahTimings(surah, ayah) else null
        }
    }

    private fun openReader(layout: ReaderLayoutMode): EveryAyahAudioPlayer {
        val quran = AssetQuranRepository(context)
        val offline = OkHttpClient.Builder().addInterceptor { throw IOException("offline") }.build()
        val vm = ReaderViewModel(
            surahNumber = 1,
            initialAyah = 1,
            quranRepository = quran,
            translationRepository = QuranEncTranslationRepository(context, offline),
            latinTransliterationRepository = AssetLatinTransliterationRepository(context),
            memorizationRepository = MemorizationRepository(database.memorizationDao()),
            mutashabihatRepository = MutashabihatRepository(quran),
            preferencesRepository = DataStoreUserPreferencesRepository(context),
            wordTimingRepository = fakeTimingRepo()
        )
        val audio = EveryAyahAudioPlayer(context, offline)
        viewModel = vm
        player = audio
        val preferences = ReaderPreferences(
            readerLayoutMode = layout,
            selectedTranslationKey = "",
            tajweedColorsEnabled = false
        )
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    ReaderScreen(
                        viewModel = vm,
                        audioPlayer = audio,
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
        waitFor { (vm.uiState.value as? ReaderUiState.Success)?.activeMushafPage != null }
        return audio
    }

    @Suppress("UNCHECKED_CAST")
    private fun setAudioState(audio: EveryAyahAudioPlayer, state: AudioPlaybackState) {
        val field = EveryAyahAudioPlayer::class.java.getDeclaredField("_state")
        field.isAccessible = true
        (field.get(audio) as MutableStateFlow<AudioPlaybackState>).value = state
    }

    private fun waitFor(condition: () -> Boolean) = rule.waitUntil(30_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun hasTag(tag: String): Boolean =
        rule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun ayahListHighlightsActiveWordClearsOnPauseAndFallsBackForMissingReciter() {
        val audio = openReader(ReaderLayoutMode.AYAH_BY_AYAH)

        // Playing alafasy at 850ms -> word index 1
        setAudioState(
            audio,
            AudioPlaybackState(
                surah = 1,
                currentAyah = 1,
                rangeStartAyah = 1,
                rangeEndAyah = 7,
                isPlaying = true,
                reciter = ReciterOption.ALAFASY,
                positionMs = 850L,
                positionUpdatedAtMs = 0L
            )
        )
        waitFor { hasTag("active_playing_word_1_1_1") }
        assertTrue(hasTag("active_playing_word_1_1_1"))

        // Pause clears word highlight
        setAudioState(
            audio,
            AudioPlaybackState(
                surah = 1,
                currentAyah = 1,
                rangeStartAyah = 1,
                rangeEndAyah = 7,
                isPlaying = false,
                reciter = ReciterOption.ALAFASY,
                positionMs = 850L,
                positionUpdatedAtMs = 0L
            )
        )
        waitFor { !hasTag("active_playing_word_1_1_1") }

        // Reciter without timing file falls back cleanly (no active word highlight tag)
        setAudioState(
            audio,
            AudioPlaybackState(
                surah = 1,
                currentAyah = 1,
                rangeStartAyah = 1,
                rangeEndAyah = 7,
                isPlaying = true,
                reciter = ReciterOption.HUSARY,
                positionMs = 850L,
                positionUpdatedAtMs = 0L
            )
        )
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodes(hasTestTag("active_playing_word_1_1_1"), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun mushaf15LineHighlightsActiveWordWhilePlaying() {
        val audio = openReader(ReaderLayoutMode.MUSHAF_PAGE)

        setAudioState(
            audio,
            AudioPlaybackState(
                surah = 1,
                currentAyah = 1,
                rangeStartAyah = 1,
                rangeEndAyah = 7,
                isPlaying = true,
                reciter = ReciterOption.ALAFASY,
                positionMs = 1500L,
                positionUpdatedAtMs = 0L
            )
        )
        waitFor { hasTag("active_playing_word_1_1_2") }
        assertTrue(hasTag("active_playing_word_1_1_2"))
    }
}
