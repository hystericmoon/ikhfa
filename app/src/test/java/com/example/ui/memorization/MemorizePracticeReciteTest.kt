package com.example.ui.memorization

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.align.AlignedWord
import com.example.align.AlignmentSnapshot
import com.example.align.ExpectedWord
import com.example.align.WordStatus
import com.example.align.WordVisibilityState
import com.example.data.AppColorPalette
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.ConcealmentStyle
import com.example.data.HideMode
import com.example.data.ReaderPreferences
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.ui.localization.ProvideLocalizedStrings
import com.example.ui.practice.PracticeSentencePart
import com.example.ui.practice.PracticeSentenceSlot
import com.example.ui.practice.parsePracticeSentence
import com.example.ui.recite.ReciteWordToken
import com.example.ui.recite.SessionSummaryView
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.IkhfaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class MemorizePracticeReciteTest {

    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `sentence parser handles English, Indonesian and reordered placeholders`() {
        val en = parsePracticeSentence("Recite %1\$s from ayah %2\$s to %3\$s and hide %4\$s")
        assertEquals(
            listOf(
                PracticeSentencePart.Text("Recite"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.SURAH),
                PracticeSentencePart.Text("from"),
                PracticeSentencePart.Text("ayah"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.START_AYAH),
                PracticeSentencePart.Text("to"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.END_AYAH),
                PracticeSentencePart.Text("and"),
                PracticeSentencePart.Text("hide"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.HIDE_MODE)
            ),
            en
        )

        val id = parsePracticeSentence("Baca %1\$s dari ayat %2\$s sampai %3\$s dan sembunyikan %4\$s")
        assertEquals(
            listOf(
                PracticeSentencePart.Text("Baca"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.SURAH),
                PracticeSentencePart.Text("dari"),
                PracticeSentencePart.Text("ayat"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.START_AYAH),
                PracticeSentencePart.Text("sampai"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.END_AYAH),
                PracticeSentencePart.Text("dan"),
                PracticeSentencePart.Text("sembunyikan"),
                PracticeSentencePart.Blank(PracticeSentenceSlot.HIDE_MODE)
            ),
            id
        )

        // Different placeholder order (e.g. hide mode before surah)
        val reordered = parsePracticeSentence("Hide %4\$s in %1\$s (%2\$s–%3\$s)")
        val slots = reordered.filterIsInstance<PracticeSentencePart.Blank>().map { it.slot }
        assertEquals(
            listOf(
                PracticeSentenceSlot.HIDE_MODE,
                PracticeSentenceSlot.SURAH,
                PracticeSentenceSlot.START_AYAH,
                PracticeSentenceSlot.END_AYAH
            ),
            slots
        )
    }

    @Test
    fun `goal gem model covers zero, partial, full, over and past-ten bar`() {
        assertEquals(GoalGemModel(0, 10, isBar = false, goalMet = false), goalGemModel(0, 10))
        assertEquals(GoalGemModel(6, 10, isBar = false, goalMet = false), goalGemModel(6, 10))
        assertEquals(GoalGemModel(10, 10, isBar = false, goalMet = true), goalGemModel(10, 10))
        assertEquals(GoalGemModel(10, 10, isBar = false, goalMet = true), goalGemModel(14, 10))
        assertEquals(GoalGemModel(12, 20, isBar = true, goalMet = false), goalGemModel(12, 20))
    }

    @Test
    fun `week day states keep days before first use as BEFORE_START, never missed`() {
        val today = 20_000L
        val states = weekDayStates(
            todayEpochDay = today,
            activeDays = setOf(today - 2, today),
            firstActiveEpochDay = today - 2,
            shieldUsedEpochDay = today - 1
        )
        assertEquals(
            listOf(
                WeekDayState.BEFORE_START,
                WeekDayState.BEFORE_START,
                WeekDayState.BEFORE_START,
                WeekDayState.BEFORE_START,
                WeekDayState.ACTIVE,
                WeekDayState.REST_DAY,
                WeekDayState.ACTIVE
            ),
            states
        )
    }

    @Test
    fun `hidden words expose no Quran text in semantics across concealment styles`() {
        val secretArabic = "تَبَارَكَ"
        val word = AlignedWord(
            expected = ExpectedWord(67, 1, 0, 0, secretArabic, "تبارك"),
            status = WordStatus.PENDING
        )
        val styles = listOf(ConcealmentStyle.PILL, ConcealmentStyle.UNDERLINE, ConcealmentStyle.GHOST)

        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    androidx.compose.foundation.layout.Column {
                        styles.forEachIndexed { idx, style ->
                            val testWord = word.copy(expected = word.expected.copy(globalIndex = idx))
                            val vis = if (idx == 2) WordVisibilityState.FIRST_LETTER else WordVisibilityState.HIDDEN
                            ReciteWordToken(
                                word = testWord,
                                preferences = ReaderPreferences(concealmentStyle = style),
                                arabicFontFamily = AmiriQuranFontFamily,
                                visibility = vis,
                                isCursor = idx == 0,
                                isDimmed = false,
                                onPeek = {}
                            )
                        }
                    }
                }
            }
        }

        styles.indices.forEach { idx ->
            val node = rule.onNodeWithTag("hidden_word_$idx").fetchSemanticsNode()
            val cd = node.config[SemanticsProperties.ContentDescription].joinToString(" ")
            val text = node.config.getOrElseNullable(SemanticsProperties.Text) { emptyList() }
                .orEmpty().joinToString(" ") { it.text }
            assertEquals(context.getString(R.string.recite_word_hidden_cd), cd)
            assertFalse("Hidden word leaked Arabic into contentDescription: $cd", cd.contains(secretArabic))
            assertFalse("Hidden word leaked Arabic into Text semantics: $text", text.contains(secretArabic))
        }
    }

    @Test
    fun `slip gem sits cleanly below word text bounds without overlap`() {
        val wrongWord = AlignedWord(
            expected = ExpectedWord(67, 1, 0, 7, "الْمُلْكُ", "الملك"),
            status = WordStatus.WRONG
        )
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    Box(Modifier.padding(16.dp)) {
                        ReciteWordToken(
                            word = wrongWord,
                            preferences = ReaderPreferences(),
                            arabicFontFamily = AmiriQuranFontFamily,
                            visibility = WordVisibilityState.VISIBLE,
                            isCursor = false,
                            isDimmed = false,
                            onPeek = {}
                        )
                    }
                }
            }
        }
        val textBounds = rule.onNodeWithTag("recite_word_text_7", useUnmergedTree = true).getBoundsInRoot()
        val gemBounds = rule.onNodeWithTag("slip_gem_7", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(
            "Expected slip gem top (${gemBounds.top}) >= word text bottom (${textBounds.bottom})",
            gemBounds.top >= textBounds.bottom
        )
    }

    @Test
    fun `session summary displays accuracy, counts and repeat weak ayat action`() {
        val surah = SurahInfo(
            number = 67,
            arabicName = "الملك",
            transliteration = "Al-Mulk",
            englishName = "The Sovereignty",
            indonesianName = "Kerajaan",
            ayahCount = 30,
            revelationType = RevelationType.MECCAN,
            bismillah = null,
            juzNumbers = listOf(29),
            juzStartAyahs = emptyMap()
        )
        val words = listOf(
            AlignedWord(ExpectedWord(67, 1, 0, 0, "تَبَارَكَ", "تبارك"), WordStatus.CORRECT),
            AlignedWord(ExpectedWord(67, 1, 1, 1, "الَّذِي", "الذي"), WordStatus.CORRECT),
            AlignedWord(ExpectedWord(67, 2, 0, 2, "الَّذِي", "الذي"), WordStatus.WRONG),
            AlignedWord(ExpectedWord(67, 2, 1, 3, "خَلَقَ", "خلق"), WordStatus.SKIPPED)
        )
        val snapshot = AlignmentSnapshot(
            words = words,
            cursor = 4,
            isComplete = true,
            correctCount = 2,
            skippedCount = 1,
            wrongCount = 1,
            hintsUsed = 1
        )
        var repeatedRange: Pair<Int, Int>? = null
        rule.setContent {
            IkhfaTheme(AppThemeMode.LIGHT, AppColorPalette.IKHFA_INDIGO) {
                ProvideLocalizedStrings(AppLanguage.ENGLISH) {
                    SessionSummaryView(
                        surah = surah,
                        startAyah = 1,
                        endAyah = 5,
                        hideMode = HideMode.HIDE_UPCOMING,
                        smartFadeLevel = 2,
                        hesitationCount = 2,
                        snapshot = snapshot,
                        elapsedSeconds = 75,
                        translations = emptyMap(),
                        translationMeta = null,
                        translationFontSizeSp = 15f,
                        onRepeatWeakRange = { s, e -> repeatedRange = s to e },
                        onJumpToAyah = { _, _ -> },
                        onNextFadePass = {},
                        onPracticeAgain = {},
                        onBackToReader = {},
                        onOpenFootnote = { _, _, _ -> },
                        onOpenAboutTranslation = {}
                    )
                }
            }
        }
        rule.onNodeWithTag("summary_accuracy_value").assertIsDisplayed()
        rule.onNodeWithText("50%").assertIsDisplayed()
        rule.onNodeWithText("Correct: 2").assertIsDisplayed()
        rule.onNodeWithText("Skipped: 1").assertIsDisplayed()
        rule.onNodeWithText("Wrong: 1").assertIsDisplayed()
        rule.onNodeWithTag("summary_repeat_weak_btn").assertIsDisplayed().performClick()
        assertEquals(2 to 2, repeatedRange)
    }
}
