package com.example.ui.home

import androidx.compose.runtime.Composable
import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ui.art.DrawingState
import com.example.ui.art.RoomDrawing
import com.example.ui.art.RoomPicture
import org.junit.Assert.assertTrue
import org.robolectric.RuntimeEnvironment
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
    private fun Home(state: BentoHomeUiState = this.state) {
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

    private val asked = mutableListOf<RoomDrawing>()
    private var books = emptySet<Int>()

    /** Plain squares in place of the drawings, so the art layer can be measured. */
    private val fakePictures = object : HomePictures {
        @Composable
        override fun picture(drawing: RoomDrawing, state: DrawingState, onHero: Boolean): State<RoomPicture?> =
            remember(drawing) {
                asked += drawing
                if (drawing == RoomDrawing.BOOKS) books = state.books
                mutableStateOf(RoomPicture(square(8), square(4)))
            }
    }

    private fun square(side: Int) = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).asImageBitmap()

    private fun homeWithArt(state: BentoHomeUiState = this.state) {
        rule.setContent {
            CompositionLocalProvider(LocalHomePictures provides fakePictures) { Home(state) }
        }
        rule.waitForIdle()
    }

    private fun motion(scale: Float) = Settings.Global.putFloat(
        ApplicationProvider.getApplicationContext<Context>().contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        scale
    )

    /** How far a card's drawing has slid from where it rests, in pixels. */
    private fun artShift(art: String, card: String): Float {
        val drawing = rule.onNodeWithTag(art, useUnmergedTree = true).fetchSemanticsNode()
        return drawing.positionInRoot.x - rule.onNodeWithTag(card).fetchSemanticsNode().positionInRoot.x
    }

    @Test
    fun aPeekingCardsDrawingSitsASmallStepAside() {
        motion(1f)
        homeWithArt()
        val aside = artShift("home_art_mushaf", "bento_card_quran")
        assertTrue("$aside", aside > px(14) && aside <= px(28) + 1)

        rule.onNodeWithTag("bento_card_quran").performClick()
        rule.waitForIdle()
        assertEquals(0f, artShift("home_art_mushaf", "bento_card_quran"), 2f)
    }

    @Test
    fun withReducedMotionTheDrawingNeverMoves() {
        motion(0f)
        homeWithArt()
        assertEquals(0f, artShift("home_art_mushaf", "bento_card_quran"), 0.5f)
    }

    @Test
    fun theDrawingsAreAskedForNearestFirstWithTheBooksOnThisDevice() {
        homeWithArt(state.copy(downloadedBooks = setOf(0, 3)))
        assertEquals(
            listOf(RoomDrawing.NUN, RoomDrawing.MUSHAF, RoomDrawing.ROSETTE, RoomDrawing.VOICE, RoomDrawing.BOOKS),
            asked.take(5)
        )
        assertEquals(setOf(0, 3), books)
    }

    @Test
    fun atDoubleTextSizeTheSheetStaysInItsCardAndScrolls() {
        RuntimeEnvironment.setFontScale(2f)
        home()
        val card = bounds("home_today_card")
        val sheet = rule.onNodeWithTag("home_sheet_today", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(sheet.top >= card.top && sheet.bottom <= card.bottom)

        rule.onNodeWithTag("home_today_resume").performScrollTo().assertIsDisplayed().performClick()
        rule.waitForIdle()
        assertEquals(listOf("resume"), opened)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-xhdpi")
    fun inAShortWindowTheSheetStandsBesideTheDrawing() {
        homeWithArt()
        val card = bounds("home_today_card")
        val sheet = rule.onNodeWithTag("home_sheet_today", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(sheet.left > card.left + card.width * 0.3f)
        rule.onNodeWithTag("home_today_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theSearchButtonOpensSearch() {
        home()
        rule.onNodeWithTag("home_floating_search_pill").performClick()
        rule.waitForIdle()
        assertEquals(listOf("search"), opened)
    }
}
