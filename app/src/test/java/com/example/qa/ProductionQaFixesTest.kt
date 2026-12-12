package com.example.qa

import com.example.recognition.GeminiTajweedCoachEngine
import com.example.ui.recite.ReciteViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Production QA regression tests verifying:
 * - Full-Surah recitation range resolution (no 7-ayah cap)
 * - Partial-range continuation bounds
 * - AI Tajweed Coach Indonesian locale mapping ("in" & "id")
 * - English / Indonesian strings.xml key parity
 */
class ProductionQaFixesTest {

    @Test
    fun resolveInitialRange_defaultsToFullSurahWithoutSevenAyahCap() {
        assertEquals(1 to 7, ReciteViewModel.resolveInitialRange(1, 0, 7))
        assertEquals(1 to 135, ReciteViewModel.resolveInitialRange(1, 0, 135))
        assertEquals(1 to 286, ReciteViewModel.resolveInitialRange(1, 0, 286))
        assertEquals(10 to 135, ReciteViewModel.resolveInitialRange(10, 0, 135))
    }

    @Test
    fun resolveInitialRange_respectsExplicitRangeAndClampsBounds() {
        assertEquals(1 to 135, ReciteViewModel.resolveInitialRange(1, 135, 135))
        assertEquals(5 to 20, ReciteViewModel.resolveInitialRange(5, 20, 135))
        assertEquals(5 to 5, ReciteViewModel.resolveInitialRange(5, 2, 135))
        assertEquals(1 to 30, ReciteViewModel.resolveInitialRange(-3, 999, 30))
    }

    @Test
    fun computeNextRange_continuesRemainingAyatUntilEndOfSurah() {
        assertEquals(8 to 135, ReciteViewModel.computeNextRange(7, 135))
        assertEquals(30 to 30, ReciteViewModel.computeNextRange(29, 30))
        assertNull(ReciteViewModel.computeNextRange(30, 30))
        assertNull(ReciteViewModel.computeNextRange(135, 135))
    }

    @Test
    fun tajweedCoachLanguage_supportsBothIndonesianLocaleCodes() {
        assertEquals(
            "Indonesian (Bahasa Indonesia)",
            GeminiTajweedCoachEngine.resolveCoachLanguageName("in")
        )
        assertEquals(
            "Indonesian (Bahasa Indonesia)",
            GeminiTajweedCoachEngine.resolveCoachLanguageName("id")
        )
        assertEquals(
            "Indonesian (Bahasa Indonesia)",
            GeminiTajweedCoachEngine.resolveCoachLanguageName("IN")
        )
        assertEquals(
            "English",
            GeminiTajweedCoachEngine.resolveCoachLanguageName("en")
        )
    }

    @Test
    fun englishAndIndonesianStrings_haveIdenticalStringKeys() {
        val enCandidates = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        )
        val idCandidates = listOf(
            File("src/main/res/values-in/strings.xml"),
            File("app/src/main/res/values-in/strings.xml")
        )
        val enFile = enCandidates.firstOrNull { it.exists() }
        val idFile = idCandidates.firstOrNull { it.exists() }
        if (enFile == null || idFile == null) return

        val keyRegex = Regex("""<string\s+name="([^"]+)"""")
        val enKeys = keyRegex.findAll(enFile.readText()).map { it.groupValues[1] }.toSet()
        val idKeys = keyRegex.findAll(idFile.readText()).map { it.groupValues[1] }.toSet()

        val missingInIndonesian = enKeys - idKeys
        val extraInIndonesian = idKeys - enKeys

        assertTrue(
            "Missing Indonesian translations: $missingInIndonesian",
            missingInIndonesian.isEmpty()
        )
        assertTrue(
            "Extra Indonesian keys not in English: $extraInIndonesian",
            extraInIndonesian.isEmpty()
        )
    }
}
