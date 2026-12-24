package com.example.ui

import android.content.res.Configuration
import android.content.res.Resources
import com.example.align.AlignedWord
import com.example.align.AlignmentSnapshot
import com.example.align.ExpectedWord
import com.example.align.RecitationMistake
import com.example.align.WordStatus
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.ui.recite.buildTasmiShareReport
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasmiShareReportTest {

    private fun resources(tag: String): Resources {
        val context = RuntimeEnvironment.getApplication()
        val config = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(tag))
        }
        return context.createConfigurationContext(config).resources
    }

    private val surah = SurahInfo(
        number = 112,
        arabicName = "الإخلاص",
        transliteration = "Al-Ikhlas",
        englishName = "Sincerity",
        indonesianName = "Ikhlas",
        ayahCount = 4,
        revelationType = RevelationType.MECCAN,
        bismillah = null,
        juzNumbers = listOf(30),
        juzStartAyahs = emptyMap()
    )

    private fun report(tag: String, mistakes: List<WordStatus>): String {
        val words = mistakes.mapIndexed { i, status ->
            AlignedWord(
                expected = ExpectedWord(112, 3, i, i, "كلمة$i", "كلمه$i"),
                status = status
            )
        }
        val snapshot = AlignmentSnapshot(words, 0, true, 8, 1, 1, 2)
        return buildTasmiShareReport(resources(tag), surah, 1, 4, snapshot, "01:05", 3)
    }

    @Test
    fun `report follows the given language with every value in its place`() {
        val english = report("en", listOf(WordStatus.SKIPPED, WordStatus.WRONG))
        assertEquals(
            "Ikhfa (إخفاء) — Tasmi' Recitation Report\nSurah: Al-Ikhlas (الإخلاص)\nPassage: Ayat 1–4\n" +
                "Accuracy: 80%  |  Duration: 01:05\n" +
                "Correct: 8 · Skipped: 1 · Wrong: 1 · Hints: 2 · Hesitations: 3\n" +
                "\nMistakes to review:\n• 112:3 — كلمة0 (skipped) ، كلمة1 (wrong)",
            english
        )

        val indonesian = report("id", listOf(WordStatus.SKIPPED, WordStatus.WRONG))
        assertTrue(indonesian, indonesian.contains("Laporan Bacaan Tasmi'"))
        assertTrue(indonesian, indonesian.endsWith("• 112:3 — كلمة0 (terlewat) ، كلمة1 (keliru)"))
    }

    @Test
    fun `clean recitation says there are no mistakes`() {
        assertTrue(report("en", emptyList()).endsWith("\nMistakes: None — clean recitation!"))
        assertTrue(report("id", emptyList()).endsWith("\nKesalahan: Tidak ada — bacaan bersih!"))
    }
}
