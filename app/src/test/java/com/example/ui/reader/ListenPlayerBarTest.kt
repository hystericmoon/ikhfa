package com.example.ui.reader

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.AudioPlaybackState
import com.example.ui.localization.LocalLocalizedResources
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp")
class ListenPlayerBarTest {

    @get:Rule
    val rule = createComposeRule()

    private var playPauseTaps = 0
    private var repeat: Int? = null
    private var speed: Float? = null

    private fun show(state: AudioPlaybackState) {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        rule.setContent {
            CompositionLocalProvider(LocalLocalizedResources provides resources) {
                MaterialTheme {
                    ListenPlayerBar(
                        audioState = state,
                        surahName = "Al-Baqarah",
                        maxAyahInSurah = 286,
                        onTogglePlayPause = { playPauseTaps++ },
                        onPrevAyah = {},
                        onNextAyah = {},
                        onStop = {},
                        onCycleRepeat = { repeat = it },
                        onToggleLoopRange = {},
                        onCycleSpeed = { speed = it },
                        onCyclePauseGap = {},
                        onApplyRange = { _, _ -> }
                    )
                }
            }
        }
    }

    private val playing = AudioPlaybackState(isPlaying = true, surah = 2, currentAyah = 3, rangeEndAyah = 286)

    @Test
    fun `controls row has five targets of at least 48dp that cycle repeat and speed`() {
        show(playing)
        listOf(
            "audio_repeat_chip",
            "audio_prev_btn",
            "audio_play_pause_btn",
            "audio_next_btn",
            "audio_speed_chip",
            "listen_sheet_handle",
            "audio_stop_btn"
        ).forEach {
            rule.onNodeWithTag(it).assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        }
        rule.onNodeWithTag("audio_repeat_chip").assertContentDescriptionEquals("Repeat: 1×").performClick()
        rule.onNodeWithTag("audio_speed_chip").assertContentDescriptionEquals("Speed: 1×").performClick()
        assertEquals(2, repeat)
        assertEquals(1.15f, speed)
    }

    @Test
    fun `shadow recite gap still offers pause`() {
        show(playing.copy(isPlaying = false, shadowPauseRemainingMs = 1500L, shadowPauseTotalMs = 3000L))
        rule.onNodeWithTag("audio_play_pause_btn").assertContentDescriptionEquals("Pause audio").performClick()
        assertEquals(1, playPauseTaps)
    }

    @Test
    fun `chevron opens and closes the settings`() {
        show(playing)
        rule.onNodeWithTag("audio_loop_range_chip").assertDoesNotExist()
        rule.onNodeWithContentDescription("Show playback settings").performClick()
        listOf("audio_loop_range_chip", "audio_pause_gap_chip", "audio_range_picker_chip").forEach {
            rule.onNodeWithTag(it).assertHeightIsAtLeast(48.dp)
        }
        rule.onNodeWithContentDescription("Hide playback settings").performClick()
        rule.onNodeWithTag("audio_loop_range_chip").assertDoesNotExist()
    }
}
