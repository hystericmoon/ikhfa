package com.example.ui.onboarding

import android.Manifest
import android.app.Application
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.theme.IkhfaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class OnboardingScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private var finished = 0
    private val goals = mutableListOf<Int>()
    private var run by mutableIntStateOf(0)

    private fun open() {
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    key(run) {
                        OnboardingScreen(onFinished = { finished++ }, onDailyGoalChosen = { goals.add(it) })
                    }
                }
            }
        }
    }

    private fun next() {
        rule.onNodeWithTag("onboarding_primary_btn").performClick()
        rule.waitForIdle()
    }

    private fun toSetup() = repeat(4) { next() }

    private fun grantMic() = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        .grantPermissions(Manifest.permission.RECORD_AUDIO)

    @Test
    fun fivePagesWithSpokenMarksAndOneMainButton() {
        open()
        val titles = listOf("Read", "Hide and recite", "Memorize", "Hadith", "Set up")
        titles.forEachIndexed { index, title ->
            rule.onNodeWithText(title).assertIsDisplayed()
            rule.onNodeWithTag("onboarding_page_marks").assertContentDescriptionEquals("Page ${index + 1} of 5")
            rule.onNodeWithTag("onboarding_skip_btn").assertIsDisplayed()
            rule.onNodeWithTag("onboarding_primary_btn")
                .assertTextContains(if (index == 4) "Start reading" else "Next")
            if (index < 4) next()
        }
        assertEquals(0, finished)
    }

    @Test
    fun skipFinishesFromEveryPageWithoutAGoal() {
        open()
        for (page in 0..4) {
            run = page + 1
            rule.waitForIdle()
            repeat(page) { next() }
            rule.onNodeWithTag("onboarding_skip_btn").performClick()
            assertEquals(page + 1, finished)
        }
        assertEquals(emptyList<Int>(), goals)
    }

    @Test
    fun finishesWithoutThePermissionAndSaysWhatThatMeans() {
        open()
        toSetup()
        rule.onNodeWithTag("onboarding_allow_mic_btn").assertIsEnabled()
        rule.onNodeWithTag("onboarding_mic_note").assertTextContains("Without it you can still read. You can turn it on later.")
        next()
        assertEquals(1, finished)
        assertEquals(emptyList<Int>(), goals)
    }

    @Test
    fun finishesWithThePermissionGranted() {
        grantMic()
        open()
        toSetup()
        rule.onNodeWithTag("onboarding_allow_mic_btn").assertIsNotEnabled().assertTextContains("Microphone allowed")
        rule.onNodeWithTag("onboarding_mic_note").assertDoesNotExist()
        next()
        assertEquals(1, finished)
    }

    @Test
    fun goalIsWrittenOnceAndOnlyTheOneChosen() {
        open()
        toSetup()
        rule.onNodeWithTag("onboarding_goal_5").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_goal_20").performScrollTo().performClick().assertIsSelected()
        assertEquals(emptyList<Int>(), goals)
        next()
        assertEquals(listOf(20), goals)
        assertEquals(1, finished)
    }

    @Test
    fun noGoalYetWritesNothing() {
        open()
        toSetup()
        rule.onNodeWithTag("onboarding_goal_10").performScrollTo().performClick()
        rule.onNodeWithTag("onboarding_goal_none").performScrollTo().performClick()
        next()
        assertEquals(emptyList<Int>(), goals)
        assertEquals(1, finished)
    }
}
