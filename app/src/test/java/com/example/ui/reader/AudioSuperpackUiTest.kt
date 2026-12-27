package com.example.ui.reader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.AppLanguage
import com.example.data.ArabicFontOption
import com.example.data.AudioPlaybackState
import com.example.data.Ayah
import com.example.ui.components.WordInspectionRequest
import com.example.ui.components.WordInspectorSheet
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class AudioSuperpackUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val sampleAyah = Ayah(
        surah = 2,
        ayah = 255,
        juz = 3,
        displayWords = listOf("ٱللَّهُ", "لَآ", "إِلَـٰهَ", "إِلَّا", "هُوَ"),
        matchWords = listOf("الله", "لا", "اله", "الا", "هو")
    )

    @Test
    fun wordInspector_showsAndInvokesPlayWordButton_whenCallbackProvided() {
        var playWordClicks = 0
        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    WordInspectorSheet(
                        request = WordInspectionRequest(sampleAyah, 1),
                        arabicFontOption = ArabicFontOption.KFGQPC_HAFS,
                        heatmap = null,
                        similarCount = 0,
                        onPlayAyahAudio = {},
                        onPlayWordAudio = { playWordClicks++ },
                        onOpenMutashabihat = {},
                        onDismiss = {}
                    )
                }
            }
        }

        rule.onNodeWithTag("word_inspector_play_word_btn")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, playWordClicks)
    }

    @Test
    fun wordInspector_hidesPlayWordButton_whenCallbackIsNull() {
        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    WordInspectorSheet(
                        request = WordInspectionRequest(sampleAyah, 1),
                        arabicFontOption = ArabicFontOption.KFGQPC_HAFS,
                        heatmap = null,
                        similarCount = 0,
                        onPlayAyahAudio = {},
                        onPlayWordAudio = null,
                        onOpenMutashabihat = {},
                        onDismiss = {}
                    )
                }
            }
        }

        assertEquals(
            0,
            rule.onAllNodesWithTag("word_inspector_play_word_btn").fetchSemanticsNodes().size
        )
    }

    @Test
    fun listenPlayerBar_showsPhraseChipWhenAvailable_andInvokesToggle() {
        var toggles = 0
        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    ListenPlayerBar(
                        audioState = AudioPlaybackState(
                            surah = 2,
                            currentAyah = 255,
                            rangeStartAyah = 255,
                            rangeEndAyah = 255,
                            isPlaying = true
                        ),
                        surahName = "Al-Baqarah",
                        maxAyahInSurah = 286,
                        onTogglePlayPause = {},
                        onPrevAyah = {},
                        onNextAyah = {},
                        onStop = {},
                        onCycleRepeat = {},
                        onToggleLoopRange = {},
                        onCycleSpeed = {},
                        onCyclePauseGap = {},
                        onApplyRange = { _, _ -> },
                        availablePhraseCount = 4,
                        onTogglePhraseMode = { toggles++ }
                    )
                }
            }
        }

        rule.onNodeWithTag("listen_sheet_handle").performClick()
        rule.onNodeWithTag("audio_phrase_mode_chip")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, toggles)
    }

    @Test
    fun listenPlayerBar_hidesPhraseChipWhenUnavailable() {
        rule.setContent {
            IkhfaTheme {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    ListenPlayerBar(
                        audioState = AudioPlaybackState(
                            surah = 1,
                            currentAyah = 1,
                            rangeStartAyah = 1,
                            rangeEndAyah = 7,
                            isPlaying = true
                        ),
                        surahName = "Al-Fatihah",
                        maxAyahInSurah = 7,
                        onTogglePlayPause = {},
                        onPrevAyah = {},
                        onNextAyah = {},
                        onStop = {},
                        onCycleRepeat = {},
                        onToggleLoopRange = {},
                        onCycleSpeed = {},
                        onCyclePauseGap = {},
                        onApplyRange = { _, _ -> },
                        availablePhraseCount = 0
                    )
                }
            }
        }

        rule.onNodeWithTag("listen_sheet_handle").performClick()
        assertEquals(
            0,
            rule.onAllNodesWithTag("audio_phrase_mode_chip").fetchSemanticsNodes().size
        )
    }
}
