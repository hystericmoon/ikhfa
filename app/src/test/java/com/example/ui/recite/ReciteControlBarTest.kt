package com.example.ui.recite

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.recognition.RecognitionStatus
import com.example.ui.localization.LocalLocalizedResources
import com.example.ui.theme.IkhfaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w844dp-h390dp-land")
class ReciteControlBarTest {

    @get:Rule
    val rule = createComposeRule()

    private fun show(recording: Boolean) {
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        rule.setContent {
            CompositionLocalProvider(LocalLocalizedResources provides resources) {
                IkhfaTheme {
                    ReciteControlBar(
                        status = RecognitionStatus.Listening,
                        audioLevel = 0.5f,
                        isRecording = recording,
                        evaluatedWords = 0,
                        slipsCount = 0,
                        canPeekWord = true,
                        onStart = {},
                        onStop = {},
                        onShowWord = {},
                        onFinish = {}
                    )
                }
            }
        }
    }

    private fun bounds(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun assertOneRow() {
        val tags = listOf("recite_start_stop_button", "recite_show_word_button", "recite_finish_button")
        tags.forEach { rule.onNodeWithTag(it).assertIsDisplayed().assertHeightIsAtLeast(48.dp) }
        tags.forEach { assertEquals(it, bounds(tags[0]).center.y, bounds(it).center.y, 1f) }
        val tall = with(rule.density) { bounds("recite_control_bar").height.toDp() }
        assertTrue("bar is $tall tall", tall < 90.dp)
    }

    @Test
    fun aShortWideWindowHasOneRow() {
        show(recording = false)
        assertOneRow()
    }

    @Test
    fun recordingInAShortWideWindowHasOneRow() {
        show(recording = true)
        assertOneRow()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp")
    fun aPortraitWindowKeepsTheTallBar() {
        show(recording = false)
        assertTrue(bounds("recite_start_stop_button").top > bounds("recite_control_bar").top + 48f)
    }
}
