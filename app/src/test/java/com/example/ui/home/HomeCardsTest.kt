package com.example.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.memorization.ReviewQueueItem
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
class HomeCardsTest {

    @get:Rule
    val rule = createComposeRule()

    private val opened = mutableListOf<String>()

    private val state = BentoHomeUiState(
        lastReadSurahNumber = 2,
        lastReadSurahName = "Al-Baqarah",
        lastReadAyah = 255,
        dueReviewCount = 2,
        firstDueReview = ReviewQueueItem(
            surah = 67, startAyah = 1, endAyah = 5, juz = 29, averageAccuracy = 80, dueSinceEpochDay = 1L
        ),
        firstDueSurahName = "Al-Mulk",
        streakDays = 5,
        offlineHadithCount = 12
    )

    private fun home() {
        rule.setContent { Home() }
        rule.waitForIdle()
    }

    @Composable
    private fun Home() {
        ProvideLocalizedStrings(AppLanguage.ENGLISH) {
            IkhfaTheme {
                BentoHomeScreen(
                    uiState = state,
                    onOpenQuranHub = { opened += "quran" },
                    onResumeReading = { opened += "resume" },
                    onStartReview = { s, a, b -> opened += "review $s $a $b" },
                    onOpenMemorizationHub = { opened += "memorize" },
                    onOpenPracticeHub = { opened += "practice" },
                    onOpenHadithHub = { opened += "hadith" },
                    onOpenSettingsHub = {},
                    onOpenSearch = { opened += "search" }
                )
            }
        }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun screen(): Rect = bounds("bento_home_screen")

    private fun px(dp: Int) = with(rule.density) { dp.dp.toPx() }

    private fun assertCentred(tag: String) = assertEquals(screen().center.x, bounds(tag).center.x, 2f)

    private fun flick(distanceDp: Int, millis: Long) {
        rule.onNodeWithTag("home_cards_row").performTouchInput {
            val start = Offset(width * 0.9f, centerY)
            swipe(start, start - Offset(distanceDp.dp.toPx(), 0f), durationMillis = millis)
        }
        rule.waitForIdle()
    }

    @Test
    fun aColdHomeShowsTodayAtTheLeftMargin() {
        home()
        assertEquals(px(16), bounds("home_today_card").left, 2f)
    }

    @Test
    fun aPeekingCardComesForwardBeforeItOpens() {
        home()
        rule.onNodeWithTag("bento_card_quran").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<String>(), opened)
        assertCentred("bento_card_quran")

        rule.onNodeWithTag("bento_card_quran").performClick()
        rule.waitForIdle()
        assertEquals(listOf("quran"), opened)
    }

    @Test
    fun eachDestinationIsOneButtonAndTheRowSaysHowMany() {
        home()
        rule.onNodeWithTag("bento_card_quran")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertTextEquals("Quran", "Read, listen and study")
        val row = rule.onNodeWithTag("home_cards_row").fetchSemanticsNode()
        assertEquals(5, row.config[SemanticsProperties.CollectionInfo].columnCount)
    }

    @Test
    fun aGentleSwipeMovesOneCard() {
        home()
        flick(distanceDp = 120, millis = 150)
        assertCentred("bento_card_quran")
    }

    @Test
    fun aHardFlickRunsToTheLastCard() {
        home()
        flick(distanceDp = 320, millis = 40)
        assertEquals(screen().right - px(16), bounds("bento_card_hadith").right, 2f)
    }

    @Test
    fun todaysButtonsStartTheReviewAndResumeReading() {
        home()
        rule.onNodeWithTag("home_today_button").performClick()
        rule.onNodeWithTag("home_today_resume").performClick()
        rule.waitForIdle()
        assertEquals(listOf("review 67 1 5", "resume"), opened)
    }

    @Test
    fun aPeekingTodayCardOnlyComesForwardEvenFromItsButtons() {
        home()
        rule.onNodeWithTag("bento_card_quran").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("home_today_button").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()

        assertEquals(emptyList<String>(), opened)
        assertEquals(px(16), bounds("home_today_card").left, 2f)
    }

    @Test
    fun theSettledCardSurvivesStateRestoration() {
        val restore = StateRestorationTester(rule)
        restore.setContent { Home() }
        rule.onNodeWithTag("bento_card_quran").performClick()
        rule.waitForIdle()

        restore.emulateSavedInstanceStateRestore()
        rule.waitForIdle()

        assertCentred("bento_card_quran")
    }

    @Test
    fun theSearchButtonOpensSearch() {
        home()
        rule.onNodeWithTag("home_floating_search_pill").performClick()
        rule.waitForIdle()
        assertEquals(listOf("search"), opened)
    }
}
