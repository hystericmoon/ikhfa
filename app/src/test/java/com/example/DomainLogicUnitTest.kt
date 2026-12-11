package com.example

import com.example.data.EveryAyahAudioPlayer
import com.example.data.FootnoteParser
import com.example.data.QuranEncTranslationRepository
import com.example.data.ReciterOption
import com.example.memorization.MemorizationStatus
import com.example.memorization.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainLogicUnitTest {

    @Test
    fun `spaced repetition increases interval on high accuracy and resets on low accuracy`() {
        val high1 = SpacedRepetition.computeNextReview(
            currentIntervalDays = 0,
            reviewCount = 0,
            accuracyPercent = 98,
            todayEpochDay = 100L,
            currentStatus = MemorizationStatus.NOT_STARTED
        )
        assertEquals(1, high1.nextIntervalDays)
        assertEquals(101L, high1.nextReviewEpochDay)

        val high2 = SpacedRepetition.computeNextReview(
            currentIntervalDays = 1,
            reviewCount = 1,
            accuracyPercent = 96,
            todayEpochDay = 101L,
            currentStatus = MemorizationStatus.MEMORIZING
        )
        assertEquals(3, high2.nextIntervalDays)
        assertEquals(MemorizationStatus.MEMORIZED, high2.suggestedStatus)

        val low = SpacedRepetition.computeNextReview(
            currentIntervalDays = 7,
            reviewCount = 3,
            accuracyPercent = 45,
            todayEpochDay = 110L,
            currentStatus = MemorizationStatus.MEMORIZED
        )
        assertEquals(0, low.nextIntervalDays)
        assertEquals(110L, low.nextReviewEpochDay)
    }

    @Test
    fun `streak counts consecutive active days ending today or yesterday`() {
        assertEquals(3, SpacedRepetition.calculateStreakDays(setOf(98L, 99L, 100L), 100L))
        assertEquals(2, SpacedRepetition.calculateStreakDays(setOf(98L, 99L), 100L))
        assertEquals(0, SpacedRepetition.calculateStreakDays(setOf(95L, 96L), 100L))
    }

    @Test
    fun `footnote parser preserves unmodified text and extracts markers and entries`() {
        val text = "Dengan menyebut nama Allah[1] Yang Maha Penyayang[2]."
        val markers = FootnoteParser.findMarkers(text)
        assertEquals(listOf("1", "2"), markers.map { it.number })
        assertEquals("[1]", text.substring(markers[0].startIndex, markers[0].endIndex))
        assertEquals("[2]", text.substring(markers[1].startIndex, markers[1].endIndex))

        val rawFootnotes = "[1]. Catatan pertama. [2]. Catatan kedua."
        val entries = FootnoteParser.parseFootnotes(rawFootnotes)
        assertEquals(2, entries.size)
        assertEquals("1", entries[0].number)
        assertEquals("2", entries[1].number)
        assertTrue(entries[0].body.contains("Catatan pertama."))
        assertTrue(entries[1].body.contains("Catatan kedua."))
    }

    @Test
    fun `translation semantic version comparison detects newer releases`() {
        assertTrue(QuranEncTranslationRepository.isNewerVersion("1.0.22", "1.0.23"))
        assertTrue(QuranEncTranslationRepository.isNewerVersion("1.0.9", "1.1.0"))
        assertFalse(QuranEncTranslationRepository.isNewerVersion("1.0.22", "1.0.22"))
        assertFalse(QuranEncTranslationRepository.isNewerVersion("1.2.0", "1.1.9"))
    }

    @Test
    fun `everyayah url formats zero-padded surah and ayah correctly`() {
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            EveryAyahAudioPlayer.buildEveryAyahUrl(ReciterOption.ALAFASY, 1, 1)
        )
        assertEquals(
            "https://everyayah.com/data/Husary_128kbps/002255.mp3",
            EveryAyahAudioPlayer.buildEveryAyahUrl(ReciterOption.HUSARY, 2, 255)
        )
        assertEquals(
            "https://everyayah.com/data/Minshawy_Murattal_128kbps/114006.mp3",
            EveryAyahAudioPlayer.buildEveryAyahUrl(ReciterOption.MINSHAWI, 114, 6)
        )
    }
}
