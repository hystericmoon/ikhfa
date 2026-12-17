package com.example.puzzle

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.AssetLatinTransliterationRepository
import com.example.data.AssetQuranRepository
import com.example.data.DataStoreUserPreferencesRepository
import com.example.data.FootnoteParser
import com.example.data.QuranEncTranslationRepository
import com.example.data.TranslationKeys
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Juz30PuzzleAndTranslationTest {

    @Test
    fun `short surah Al-Asr 103 generates single stage with all 3 puzzle types and hints`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = AssetQuranRepository(context)
        val translationRepo = QuranEncTranslationRepository(context)
        val latinRepo = AssetLatinTransliterationRepository(context)

        val surahs = quranRepo.getSurahs()
        val alAsr = surahs.first { it.number == 103 }
        val stages = SurahPuzzleEngine.computeStages(alAsr.number, alAsr.ayahCount)
        assertEquals(1, stages.size)
        assertEquals(1, stages.first().startAyah)
        assertEquals(3, stages.first().endAyah)

        val juz30Pool = (78..114).flatMap { quranRepo.getAyatForSurah(it) }
        val surahAyat = quranRepo.getAyatForSurah(103)
        val latinMap = latinRepo.getSurahTransliterations(103)
        val transMap = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 103)

        val round = SurahPuzzleEngine.generateRound(
            surah = alAsr,
            stage = stages.first(),
            surahAyat = surahAyat,
            juz30AyatPool = juz30Pool,
            latinByAyah = latinMap,
            translationsByAyah = transMap,
            random = Random(103)
        )

        assertTrue("Expected at least 3 questions for Al-Asr", round.questions.size >= 3)
        assertTrue(round.questions.any { it is PuzzleQuestion.FillMissingWords })
        assertTrue(round.questions.any { it is PuzzleQuestion.ContinueAyah })
        assertTrue(round.questions.any { it is PuzzleQuestion.FillMissingAyah })

        round.questions.forEach { q ->
            assertEquals(103, q.surah)
            assertFalse("Latin hint missing on Al-Asr ayah ${q.targetAyahNumber}", q.latinHint.isNullOrBlank())
            assertFalse("Kemenag hint missing on Al-Asr ayah ${q.targetAyahNumber}", q.translationHint.isNullOrBlank())
            assertQuestionValid(q)
        }
    }

    @Test
    fun `multi-stage longer surah An-Naba 78 splits cleanly into 5 to 6 ayah stages`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = AssetQuranRepository(context)
        val translationRepo = QuranEncTranslationRepository(context)
        val latinRepo = AssetLatinTransliterationRepository(context)

        val anNaba = quranRepo.getSurah(78)
        assertNotNull(anNaba)
        val stages = SurahPuzzleEngine.computeStages(anNaba!!.number, anNaba.ayahCount)
        assertTrue("An-Naba (40 ayahs) should split into multiple stages", stages.size >= 6)
        assertEquals(1, stages.first().startAyah)
        assertEquals(anNaba.ayahCount, stages.last().endAyah)

        // Verify contiguous coverage and kid-friendly 5–6 ayah stage sizing
        var expectedStart = 1
        stages.forEachIndexed { idx, stage ->
            assertEquals(idx, stage.stageIndex)
            assertEquals(stages.size, stage.totalStages)
            assertEquals(expectedStart, stage.startAyah)
            assertTrue("Stage size ${stage.ayahCount} outside 5..6", stage.ayahCount in 5..6)
            expectedStart = stage.endAyah + 1
        }
        assertEquals(anNaba.ayahCount + 1, expectedStart)

        val juz30Pool = (78..114).flatMap { quranRepo.getAyatForSurah(it) }
        val surahAyat = quranRepo.getAyatForSurah(78)
        val latinMap = latinRepo.getSurahTransliterations(78)
        val transMap = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 78)

        stages.forEach { stage ->
            val round = SurahPuzzleEngine.generateRound(
                surah = anNaba,
                stage = stage,
                surahAyat = surahAyat,
                juz30AyatPool = juz30Pool,
                latinByAyah = latinMap,
                translationsByAyah = transMap,
                random = Random(7800 + stage.stageIndex)
            )
            assertTrue(round.questions.size >= 3)
            assertTrue(round.questions.any { it is PuzzleQuestion.FillMissingWords })
            assertTrue(round.questions.any { it is PuzzleQuestion.ContinueAyah })
            assertTrue(round.questions.any { it is PuzzleQuestion.FillMissingAyah })
            round.questions.forEach { assertQuestionValid(it) }
        }
    }

    @Test
    fun `all 37 Juz 30 surahs and every stage generate valid non-empty questions`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quranRepo = AssetQuranRepository(context)
        val translationRepo = QuranEncTranslationRepository(context)
        val latinRepo = AssetLatinTransliterationRepository(context)

        val allSurahs = quranRepo.getSurahs()
        val shortestFirst = SurahPuzzleEngine.filterAndSortJuz30Surahs(allSurahs, PuzzleSortOrder.SHORTEST_FIRST)
        val surahOrder = SurahPuzzleEngine.filterAndSortJuz30Surahs(allSurahs, PuzzleSortOrder.SURAH_ORDER)

        assertEquals(37, shortestFirst.size)
        assertEquals(37, surahOrder.size)
        assertEquals(78, surahOrder.first().number)
        assertEquals(114, surahOrder.last().number)
        assertEquals(3, shortestFirst.first().ayahCount)
        assertTrue(shortestFirst.last().ayahCount >= 40)

        val juz30Pool = surahOrder.flatMap { quranRepo.getAyatForSurah(it.number) }

        surahOrder.forEach { surah ->
            val stages = SurahPuzzleEngine.computeStages(surah.number, surah.ayahCount)
            assertTrue("Surah ${surah.number} must have >= 1 stage", stages.isNotEmpty())
            assertEquals(1, stages.first().startAyah)
            assertEquals(surah.ayahCount, stages.last().endAyah)

            val surahAyat = quranRepo.getAyatForSurah(surah.number)
            val latinMap = latinRepo.getSurahTransliterations(surah.number)
            val transMap = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, surah.number)

            stages.forEach { stage ->
                val round = SurahPuzzleEngine.generateRound(
                    surah = surah,
                    stage = stage,
                    surahAyat = surahAyat,
                    juz30AyatPool = juz30Pool,
                    latinByAyah = latinMap,
                    translationsByAyah = transMap,
                    random = Random(surah.number * 100 + stage.stageIndex)
                )
                assertTrue(
                    "Surah ${surah.number} stage ${stage.stageIndex} should have >= 3 questions",
                    round.questions.size >= 3
                )
                assertTrue(
                    "Missing FillMissingWords in Surah ${surah.number} stage ${stage.stageIndex}",
                    round.questions.any { it is PuzzleQuestion.FillMissingWords }
                )
                assertTrue(
                    "Missing ContinueAyah in Surah ${surah.number} stage ${stage.stageIndex}",
                    round.questions.any { it is PuzzleQuestion.ContinueAyah }
                )
                assertTrue(
                    "Missing FillMissingAyah in Surah ${surah.number} stage ${stage.stageIndex}",
                    round.questions.any { it is PuzzleQuestion.FillMissingAyah }
                )
                round.questions.forEach { q ->
                    assertQuestionValid(q)
                }
            }
        }
    }

    @Test
    fun `kemenag RI official translation loads all 6236 ayahs offline with attribution and EQuran parser`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val translationRepo = QuranEncTranslationRepository(context)

        val available = translationRepo.getAvailableTranslations()
        val kemenagMeta = available.firstOrNull { it.key == TranslationKeys.INDONESIAN_KEMENAG }
        assertNotNull("Kemenag RI translation must be listed in translations_index.json", kemenagMeta)
        assertEquals("id", kemenagMeta!!.language)
        assertTrue(kemenagMeta.title.contains("Kemenag", ignoreCase = true))
        assertTrue(kemenagMeta.publisher.contains("Lajnah", ignoreCase = true))

        // Default translation for Indonesian should be Kemenag RI
        assertEquals(TranslationKeys.INDONESIAN_KEMENAG, AppLanguage.INDONESIAN.defaultTranslationKey())

        // Verify all 6,236 ayahs are bundled offline
        val allKemenag = translationRepo.getAllTranslationsFlat(TranslationKeys.INDONESIAN_KEMENAG)
        assertEquals(6236, allKemenag.size)
        assertTrue(allKemenag.all { it.text.isNotBlank() })

        // Spot-check Al-Fatihah 1:1 and Al-Asr 103:1
        val fatihah = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 1)
        assertEquals(7, fatihah.size)
        assertTrue(fatihah[1]!!.text.contains("Allah", ignoreCase = true))

        val alAsr = translationRepo.getSurahTranslations(TranslationKeys.INDONESIAN_KEMENAG, 103)
        assertEquals(3, alAsr.size)
        assertTrue(alAsr[1]!!.text.contains("masa", ignoreCase = true))

        // Verify report-issue URL routes to EQuran.id for Kemenag RI
        assertEquals(
            "https://equran.id/surat/103",
            FootnoteParser.reportIssueUrl(TranslationKeys.INDONESIAN_KEMENAG, 103, 1, "id")
        )

        // Verify EQuran.id fallback JSON parser works cleanly
        val sampleEquranJson = """
            {
              "code": 200,
              "data": {
                "nomor": 103,
                "ayat": [
                  { "nomorAyat": 1, "teksIndonesia": "Demi masa," },
                  { "nomorAyat": 2, "teksIndonesia": "sesungguhnya manusia benar-benar berada dalam kerugian," },
                  { "nomorAyat": 3, "teksIndonesia": "kecuali orang-orang yang beriman dan beramal saleh." }
                ]
              }
            }
        """.trimIndent()
        val parsed = QuranEncTranslationRepository.parseEquranSurahTranslations(sampleEquranJson, 103)
        assertEquals(3, parsed.size)
        assertEquals("Demi masa,", parsed[1]?.text)
    }

    @Test
    fun `latin transliteration loads all 6236 ayahs offline across all 114 surahs`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val latinRepo = AssetLatinTransliterationRepository(context)

        var totalAyat = 0
        for (surah in 1..114) {
            val map = latinRepo.getSurahTransliterations(surah)
            assertTrue("Surah $surah missing Latin transliteration", map.isNotEmpty())
            totalAyat += map.size
        }
        assertEquals(6236, totalAyat)

        val basmalah = latinRepo.getAyahTransliteration(1, 1)
        assertNotNull(basmalah)
        assertTrue(basmalah!!.contains("Bismill", ignoreCase = true))

        val alAsr1 = latinRepo.getAyahTransliteration(103, 1)
        assertNotNull(alAsr1)
        assertTrue(alAsr1!!.isNotBlank())
    }

    @Test
    fun `ReaderPreferences persists showLatinTransliteration and Kemenag translation and puzzle stars persist best score`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = DataStoreUserPreferencesRepository(context)

        // Default showLatinTransliteration should be false
        assertFalse(prefsRepo.preferences.first().showLatinTransliteration)

        prefsRepo.setShowLatinTransliteration(true)
        assertTrue(prefsRepo.preferences.first().showLatinTransliteration)

        prefsRepo.setSelectedTranslationKey(TranslationKeys.INDONESIAN_KEMENAG)
        assertEquals(TranslationKeys.INDONESIAN_KEMENAG, prefsRepo.preferences.first().selectedTranslationKey)

        prefsRepo.setShowLatinTransliteration(false)
        assertFalse(prefsRepo.preferences.first().showLatinTransliteration)

        // Puzzle stars persistence keeps best score per stage
        val puzzleRepo = DataStorePuzzleProgressRepository(context)
        puzzleRepo.recordStageStars(surahNumber = 103, stageIndex = 0, stars = 2)
        assertEquals(2, puzzleRepo.progress.first().starsForStage(103, 0))

        // Lower replay score should NOT overwrite higher best star count
        puzzleRepo.recordStageStars(surahNumber = 103, stageIndex = 0, stars = 1)
        assertEquals(2, puzzleRepo.progress.first().starsForStage(103, 0))

        // Higher score upgrades saved star count
        puzzleRepo.recordStageStars(surahNumber = 103, stageIndex = 0, stars = 3)
        assertEquals(3, puzzleRepo.progress.first().starsForStage(103, 0))
        assertEquals(3, puzzleRepo.progress.first().starsForSurah(103, 1))
    }

    private fun assertQuestionValid(question: PuzzleQuestion) {
        when (question) {
            is PuzzleQuestion.FillMissingWords -> {
                assertTrue("FillMissingWords must have >= 1 blank", question.blankIndices.isNotEmpty())
                assertEquals(question.blankIndices.size, question.correctWords.size)
                assertTrue(
                    "Word tray must have choices + distractors",
                    question.wordChoices.size >= question.correctWords.size + 2
                )
                assertTrue(question.wordChoices.all { it.text.isNotBlank() })
                val choiceTexts = question.wordChoices.map { it.text }
                question.correctWords.forEach { expected ->
                    assertTrue(
                        "Correct word '$expected' missing from wordChoices on ${question.surah}:${question.targetAyahNumber}",
                        choiceTexts.contains(expected)
                    )
                }
            }
            is PuzzleQuestion.ContinueAyah -> {
                assertTrue("ContinueAyah promptWords must be non-empty", question.promptWords.isNotEmpty())
                assertTrue("ContinueAyah must have >= 3 choices", question.choices.size >= 3)
                assertEquals(1, question.choices.count { it.isCorrect })
                assertTrue(question.choices.all { it.text.isNotBlank() })
            }
            is PuzzleQuestion.FillMissingAyah -> {
                assertTrue("FillMissingAyah must have sequenceSlots", question.sequenceSlots.isNotEmpty())
                assertEquals(1, question.sequenceSlots.count { it is AyahSequenceSlot.Missing })
                assertTrue("FillMissingAyah must have >= 3 choices", question.choices.size >= 3)
                assertEquals(1, question.choices.count { it.isCorrect })
                assertTrue(question.choices.all { it.text.isNotBlank() })
            }
        }
    }
}
